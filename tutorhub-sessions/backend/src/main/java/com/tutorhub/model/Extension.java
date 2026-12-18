package com.tutorhub.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "session_extensions", indexes = @Index(columnList = "session_id"))
public class Extension {
  @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
  public Long id;
  @Column(name = "session_id", nullable = false)
  public Long sessionId;
  @JsonFormat(pattern = "HH:mm")
  public LocalTime oldEndTime;
  @JsonFormat(pattern = "HH:mm")
  public LocalTime newEndTime;
  public int extraHours;
  public int fee;
  public LocalDate createdDate;

  protected Extension() {}

  public Extension(TutoringSession session, int hours, int fee, LocalDate date) {
    sessionId = session.getId();
    oldEndTime = session.getEndTime();
    newEndTime = oldEndTime.plusHours(hours);
    extraHours = hours;
    this.fee = fee;
    createdDate = date;
  }
}
