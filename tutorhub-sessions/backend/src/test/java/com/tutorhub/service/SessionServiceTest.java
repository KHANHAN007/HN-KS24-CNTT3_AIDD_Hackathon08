package com.tutorhub.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.Student;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class SessionServiceTest {
  private final TutoringSessionRepository sessions = mock(TutoringSessionRepository.class);
  private final LocalDate today = LocalDate.of(2026, 12, 23);
  private final SessionService service = new SessionService(sessions, null, null, null, today.toString());

  @Test
  void earlyDepartureBillsOnlyTheDeliveredHour() {
    Student student = new Student();
    student.setPoints(120);
    TutoringSession session = new TutoringSession();
    session.setStudent(student);
    session.setStatus(SessionStatus.CONFIRMED);
    session.setSessionDate(today);
    session.setHours(2);
    session.setPrice(400000);
    when(sessions.findById(1L)).thenReturn(Optional.of(session));

    var result = service.complete(1L, 0, 1);

    assertEquals(200000, session.getPaidAmount());
    assertEquals(20, session.getPointsEarned());
    assertEquals(140, result.get("studentPoints"));
    assertEquals(1, session.getActualHours());
    assertEquals(2, session.getHours());
    assertEquals(today, session.getCompletedDate());
  }

  @Test
  void reportRoundsHalfUpAndExcludesOpenSessions() {
    var rows = new ArrayList<TutoringSession>();
    for (int i = 0; i < 7; i++) {
      var completed = new TutoringSession();
      completed.setStatus(SessionStatus.COMPLETED);
      completed.setPaidAmount(135000);
      rows.add(completed);
    }
    var cancelled = new TutoringSession();
    cancelled.setStatus(SessionStatus.CANCELLED);
    rows.add(cancelled);
    rows.add(new TutoringSession());
    when(sessions.findBySessionDateBetween(today, today)).thenReturn(rows);

    var report = service.report(today.toString(), today.toString());

    assertEquals(13L, report.get("cancellationRate"));
    assertEquals(945000L, report.get("revenue"));
    assertEquals(7L, report.get("completed"));
    assertEquals(1L, report.get("cancelled"));
  }
}
