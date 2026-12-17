package com.pawcare.dto;

import com.pawcare.model.KennelType;
import java.time.LocalDate;
import java.util.Map;

public record DailyStayReport(LocalDate date, Map<KennelType, Occupancy> occupancy, Revenue revenue) {
  public record Occupancy(long booked, long available) {}

  public record Revenue(long count, long totalPrice, long totalFee, long discount, long finalAmount) {}
}
