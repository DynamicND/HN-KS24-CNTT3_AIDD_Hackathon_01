package com.pawcare.service;

import com.pawcare.dto.CreateStayRequest;
import com.pawcare.dto.DailyStayReport;
import com.pawcare.dto.DailyStayReport.Occupancy;
import com.pawcare.dto.DailyStayReport.Revenue;
import com.pawcare.dto.RescheduleStayResponse;
import com.pawcare.exception.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.RescheduleLog;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StayService {
  public static final int MAX_CAPACITY_PER_TYPE = 4;
  private static final int MAX_RESCHEDULE_COUNT = 2;
  private static final int MAX_LOYALTY_DISCOUNT = 100_000;

  private final StayRepository stayRepository;
  private final RescheduleLogRepository rescheduleLogRepository;
  private final String configuredToday;

  public StayService(
      StayRepository stayRepository,
      RescheduleLogRepository rescheduleLogRepository,
      @Value("${pawcare.today:2026-12-20}") String configuredToday) {
    this.stayRepository = stayRepository;
    this.rescheduleLogRepository = rescheduleLogRepository;
    this.configuredToday = configuredToday;
  }

  public LocalDate getToday() {
    return LocalDate.parse(configuredToday);
  }

  public LocalDate parseStrictDate(String rawDate, String fieldName) {
    if (rawDate == null || !rawDate.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " must be a valid YYYY-MM-DD date");
    }
    try {
      return LocalDate.parse(rawDate);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, fieldName + " is not a valid calendar date");
    }
  }

  public List<Stay> listStays(String statusFilter, String petNameFilter) {
    StayStatus status = parseStatusFilter(statusFilter);
    String petName = petNameFilter == null ? "" : petNameFilter.strip().toLowerCase(Locale.ROOT);
    return stayRepository.findAllByOrderByIdAsc().stream()
        .filter(stay -> status == null || stay.getStatus() == status)
        .filter(stay -> petName.isEmpty() || stay.getPetName().toLowerCase(Locale.ROOT).contains(petName))
        .toList();
  }

  private StayStatus parseStatusFilter(String statusFilter) {
    if (statusFilter == null || statusFilter.isEmpty()) {
      return null;
    }
    try {
      return StayStatus.valueOf(statusFilter);
    } catch (IllegalArgumentException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "status must be BOOKED, CANCELLED or COMPLETED");
    }
  }

  @Transactional
  public Stay cancelStay(Long id) {
    Stay stay = findStayForUpdate(id);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");
    }
    stay.setStatus(StayStatus.CANCELLED);
    return stay;
  }

  // Both booking writes use SERIALIZABLE so the capacity check holds through commit.
  @Transactional(isolation = Isolation.SERIALIZABLE)
  public RescheduleStayResponse rescheduleStay(Long id, String rawNewDate) {
    LocalDate newDate = parseStrictDate(rawNewDate, "newDate");
    LocalDate today = getToday();
    if (newDate.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate cannot be before TODAY");
    }

    Stay stay = findStayForUpdate(id);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be rescheduled");
    }
    LocalDate oldDate = stay.getCheckInDate();
    if (oldDate.equals(newDate)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "newDate must differ from checkInDate");
    }
    if (stay.getRescheduleCount() >= MAX_RESCHEDULE_COUNT) {
      throw new ApiException(HttpStatus.CONFLICT, "Maximum reschedule limit (2) reached");
    }
    long daysBefore = ChronoUnit.DAYS.between(today, oldDate);
    if (daysBefore < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot reschedule after the check-in date");
    }
    requireAvailableCapacity(newDate, stay.getKennelType());

    int fee = calculateRescheduleFee(stay.getTotalPrice(), daysBefore);
    stay.setCheckInDate(newDate);
    stay.setRescheduleCount(stay.getRescheduleCount() + 1);
    stay.setTotalFee(stay.getTotalFee() + fee);
    rescheduleLogRepository.save(new RescheduleLog(stay, oldDate, newDate, daysBefore, fee, today));
    return new RescheduleStayResponse(stay, fee, rescheduleLogRepository.findByStay_IdOrderByIdAsc(id));
  }

  public List<RescheduleLog> getRescheduleHistory(Long id) {
    if (!stayRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Stay not found");
    }
    return rescheduleLogRepository.findByStay_IdOrderByIdAsc(id);
  }

  private int calculateRescheduleFee(int totalPrice, long daysBefore) {
    if (daysBefore >= 3) {
      return 0;
    }
    return roundPercentage(totalPrice, daysBefore == 0 ? 30 : 15);
  }

  @Transactional
  public Stay completeStay(Long id, String rawLoyaltyCode) {
    Stay stay = findStayForUpdate(id);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be completed");
    }
    LocalDate today = getToday();
    if (stay.getCheckInDate().isAfter(today)) {
      throw new ApiException(HttpStatus.CONFLICT, "Cannot complete before the check-in date");
    }

    int discount = calculateDiscount(stay, rawLoyaltyCode);
    stay.setDiscount(discount);
    stay.setFinalAmount(stay.getTotalPrice() + stay.getTotalFee() - discount);
    stay.setCompletedDate(today);
    stay.setStatus(StayStatus.COMPLETED);
    return stay;
  }

  private int calculateDiscount(Stay stay, String rawLoyaltyCode) {
    String code = rawLoyaltyCode == null ? "" : rawLoyaltyCode.strip();
    if (code.isEmpty()) {
      return 0;
    }
    if (!code.equals("PAW10")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "loyaltyCode must be PAW10");
    }
    if (stay.getNights() < 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "PAW10 requires at least 2 nights");
    }
    return Math.min(MAX_LOYALTY_DISCOUNT, roundPercentage(stay.getTotalPrice(), 10));
  }

  private int roundPercentage(int amount, int percentage) {
    return (int) ((amount * (long) percentage + 50) / 100);
  }

  private Stay findStayForUpdate(Long id) {
    return stayRepository.findOneById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Stay not found"));
  }

  @Transactional(readOnly = true)
  public DailyStayReport getDailyReport(String rawDate) {
    LocalDate date = parseStrictDate(rawDate, "date");
    Map<KennelType, Long> bookedByType = new EnumMap<>(KennelType.class);
    for (Stay stay : stayRepository.findByCheckInDateAndStatus(date, StayStatus.BOOKED)) {
      bookedByType.merge(stay.getKennelType(), 1L, Long::sum);
    }
    Map<KennelType, Occupancy> occupancy = new EnumMap<>(KennelType.class);
    for (KennelType type : KennelType.values()) {
      long booked = bookedByType.getOrDefault(type, 0L);
      occupancy.put(type, new Occupancy(booked, MAX_CAPACITY_PER_TYPE - booked));
    }

    List<Stay> completed = stayRepository.findByCompletedDateAndStatus(date, StayStatus.COMPLETED);
    long totalPrice = 0;
    long totalFee = 0;
    long discount = 0;
    long finalAmount = 0;
    for (Stay stay : completed) {
      totalPrice += stay.getTotalPrice();
      totalFee += stay.getTotalFee();
      discount += stay.getDiscount();
      finalAmount += stay.getFinalAmount();
    }
    return new DailyStayReport(date, occupancy,
        new Revenue(completed.size(), totalPrice, totalFee, discount, finalAmount));
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public Stay createStay(CreateStayRequest request) {
    if (request == null || request.getPetName() == null || request.getPetName().isBlank()
        || request.getOwnerName() == null || request.getOwnerName().isBlank()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "petName and ownerName are required");
    }
    KennelType kennelType;
    try {
      kennelType = KennelType.valueOf(request.getKennelType());
    } catch (Exception ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "kennelType must be SMALL or LARGE");
    }
    LocalDate checkInDate = parseStrictDate(request.getCheckInDate(), "checkInDate");
    if (checkInDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Cannot book a date in the past");
    }
    if (request.getNights() == null || request.getNights() < 1 || request.getNights() > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "nights must be between 1 and 30");
    }
    requireAvailableCapacity(checkInDate, kennelType);

    Stay stay = new Stay();
    stay.setPetName(request.getPetName().trim());
    stay.setOwnerName(request.getOwnerName().trim());
    stay.setKennelType(kennelType);
    stay.setCheckInDate(checkInDate);
    stay.setNights(request.getNights());
    stay.setTotalPrice(kennelType.getPricePerNight() * request.getNights());
    stay.setStatus(StayStatus.BOOKED);
    return stayRepository.save(stay);
  }

  private void requireAvailableCapacity(LocalDate checkInDate, KennelType kennelType) {
    long usedCapacity = stayRepository.countByCheckInDateAndKennelTypeAndStatus(
        checkInDate, kennelType, StayStatus.BOOKED);
    if (usedCapacity >= MAX_CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "No available kennels for this date");
    }
  }
}
