package com.pawcare.repository;

import com.pawcare.model.KennelType;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface StayRepository extends JpaRepository<Stay, Long> {
  List<Stay> findAllByOrderByIdAsc();
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<Stay> findOneById(Long id);

  List<Stay> findByCheckInDateAndStatus(LocalDate checkInDate, StayStatus status);
  List<Stay> findByCompletedDateAndStatus(LocalDate completedDate, StayStatus status);
  long countByCheckInDateAndKennelTypeAndStatus(LocalDate checkInDate, KennelType kennelType, StayStatus status);
}
