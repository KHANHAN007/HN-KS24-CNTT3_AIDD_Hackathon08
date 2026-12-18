package com.tutorhub.repository;

import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.TutoringSession;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TutoringSessionRepository extends JpaRepository<TutoringSession, Long> {
  @org.springframework.data.jpa.repository.Query("""
      select s from TutoringSession s
      where (:status is null or s.status = :status)
        and (:studentId is null or s.student.id = :studentId)
      order by s.sessionDate desc, s.startTime asc, s.id asc
      """)
  List<TutoringSession> search(SessionStatus status, Long studentId);

  List<TutoringSession> findByTutorIdAndSessionDateAndStatusNot(Long tutorId, LocalDate sessionDate, SessionStatus status);

  List<TutoringSession> findByStudentIdAndSessionDateAndStatusNot(Long studentId, LocalDate sessionDate, SessionStatus status);

  List<TutoringSession> findByStudentIdAndSessionDateBetweenAndStatusNot(
      Long studentId, LocalDate from, LocalDate to, SessionStatus status);

  List<TutoringSession> findBySessionDateBetween(LocalDate from, LocalDate to);
}
