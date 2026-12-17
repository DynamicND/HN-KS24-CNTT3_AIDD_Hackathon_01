package com.pawcare.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "reschedule_logs", indexes = @Index(columnList = "stay_id, id"))
public class RescheduleLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @JsonIgnore
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "stay_id", nullable = false)
  private Stay stay;

  @Column(nullable = false)
  private LocalDate oldDate;

  @Column(nullable = false)
  private LocalDate newDate;

  @Column(nullable = false)
  private long daysBefore;

  @Column(nullable = false)
  private int fee;

  @Column(nullable = false)
  private LocalDate createdAt;

  protected RescheduleLog() {}

  public RescheduleLog(
      Stay stay, LocalDate oldDate, LocalDate newDate, long daysBefore, int fee, LocalDate createdAt) {
    this.stay = stay;
    this.oldDate = oldDate;
    this.newDate = newDate;
    this.daysBefore = daysBefore;
    this.fee = fee;
    this.createdAt = createdAt;
  }

  public Long getId() { return id; }
  public LocalDate getOldDate() { return oldDate; }
  public LocalDate getNewDate() { return newDate; }
  public long getDaysBefore() { return daysBefore; }
  public int getFee() { return fee; }
  public LocalDate getCreatedAt() { return createdAt; }
}
