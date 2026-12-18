package com.tutorhub.service;

import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.exception.ApiException;
import com.tutorhub.model.SessionStatus;
import com.tutorhub.model.Student;
import com.tutorhub.model.Tutor;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.repository.StudentRepository;
import com.tutorhub.repository.TutorRepository;
import com.tutorhub.repository.TutoringSessionRepository;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import com.tutorhub.model.Extension;
import com.tutorhub.repository.ExtensionRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class SessionService {
  public static final LocalTime OPENING_TIME = LocalTime.of(8, 0);
  public static final LocalTime CLOSING_TIME = LocalTime.of(21, 0);
  public static final int MAX_BOOKED_HOURS = 3;

  private final TutoringSessionRepository sessionRepository;
  private final TutorRepository tutorRepository;
  private final StudentRepository studentRepository;
  private final String configuredToday;
  private final ExtensionRepository extensions;

  public SessionService(
      TutoringSessionRepository sessionRepository,
      TutorRepository tutorRepository,
      StudentRepository studentRepository,
      ExtensionRepository extensions,
      @Value("${tutorhub.today:2026-12-23}") String configuredToday) {
    this.sessionRepository = sessionRepository;
    this.tutorRepository = tutorRepository;
    this.studentRepository = studentRepository;
    this.extensions = extensions;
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

  public List<Tutor> listTutors() {
    return tutorRepository.findAllByOrderByIdAsc();
  }

  public List<Student> listStudents() {
    return studentRepository.findAllByOrderByIdAsc();
  }

  public List<TutoringSession> listSessions(String statusFilter, String studentId) {
    SessionStatus status = null;
    if (statusFilter != null && !statusFilter.isEmpty()) {
      try {
        status = SessionStatus.valueOf(statusFilter);
      } catch (IllegalArgumentException ex) {
        throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status filter");
      }
    }

    if (studentId == null) return sessionRepository.search(status, null);
    long id;
    try {
      if (!studentId.matches("[0-9]+")) throw new NumberFormatException();
      id = Long.parseLong(studentId);
      if (id < 1) throw new NumberFormatException();
    } catch (NumberFormatException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "studentId phải là số nguyên dương");
    }
    if (!studentRepository.existsById(id)) {
      throw new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy học viên");
    }
    return sessionRepository.search(status, id);
  }

  private TutoringSession findSession(Long id) {
    return sessionRepository.findById(id)
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy buổi học"));
  }

  private void require(boolean allowed, String reason) {
    if (!allowed) throw new ApiException(HttpStatus.CONFLICT, reason);
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public TutoringSession confirm(Long id) {
    TutoringSession session = findSession(id);
    require(session.getStatus() == SessionStatus.PENDING, "Buổi phải ở trạng thái chờ xác nhận");
    require(!session.getSessionDate().isBefore(getToday()), "Đã qua ngày học");
    session.setStatus(SessionStatus.CONFIRMED);
    return session;
  }

  /** Hours of the student's sessions (not CANCELLED) in the Monday-Sunday week of the given date. */
  private int bookedHoursInWeek(Long studentId, LocalDate date, Long ignoredSessionId) {
    LocalDate weekStart = date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
    LocalDate weekEnd = weekStart.plusDays(6);
    return sessionRepository
        .findByStudentIdAndSessionDateBetweenAndStatusNot(studentId, weekStart, weekEnd, SessionStatus.CANCELLED)
        .stream()
        .filter(s -> !s.getId().equals(ignoredSessionId))
        .mapToInt(TutoringSession::getHours)
        .sum();
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public TutoringSession createSession(CreateSessionRequest request) {
    if (request == null || request.getTutorId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "tutorId is required");
    }
    if (request.getStudentId() == null) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "studentId is required");
    }
    Tutor tutor = tutorRepository.findById(request.getTutorId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Tutor not found"));
    Student student = studentRepository.findById(request.getStudentId())
        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
    LocalDate sessionDate = parseStrictDate(request.getSessionDate(), "sessionDate");
    if (sessionDate.isBefore(getToday())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "sessionDate cannot be in the past");
    }
    String rawStart = request.getStartTime();
    if (rawStart == null || !rawStart.matches("^\\d{2}:00$")) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime must be a whole hour HH:00");
    }
    LocalTime startTime;
    try {
      startTime = LocalTime.parse(rawStart);
    } catch (DateTimeParseException ex) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "startTime is not a valid time");
    }
    Integer hours = request.getHours();
    if (hours == null || hours < 1 || hours > MAX_BOOKED_HOURS) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "hours must be 1, 2 or 3");
    }
    if (startTime.isBefore(OPENING_TIME) || startTime.getHour() + hours > CLOSING_TIME.getHour()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "A session must be between 08:00 and 21:00");
    }
    if (!sessionRepository.findByTutorIdAndSessionDateAndStatusNot(
        tutor.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Tutor already has a session on this date");
    }
    if (!sessionRepository.findByStudentIdAndSessionDateAndStatusNot(
        student.getId(), sessionDate, SessionStatus.CANCELLED).isEmpty()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student already has a session on this date");
    }
    if (bookedHoursInWeek(student.getId(), sessionDate, -1L) + hours > student.getWeeklyHourLimit()) {
      throw new ApiException(HttpStatus.CONFLICT, "Student weekly hour limit exceeded");
    }

    TutoringSession session = new TutoringSession();
    session.setTutor(tutor);
    session.setStudent(student);
    session.setSessionDate(sessionDate);
    session.setStartTime(startTime);
    session.setHours(hours);
    session.setPrice(hours * tutor.getHourlyRate());
    session.setStatus(SessionStatus.PENDING);
    return sessionRepository.save(session);
  }

  public Map<String, Object> detail(Long id) {
    return Map.of("session", findSession(id), "history", extensions.findBySessionIdOrderById(id));
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public Map<String, Object> extend(Long id, int extraHours) {
    if (extraHours < 1 || extraHours > 2) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Chỉ được thêm 1 hoặc 2 giờ");
    }
    TutoringSession session = findSession(id);
    require(session.getStatus() == SessionStatus.PENDING || session.getStatus() == SessionStatus.CONFIRMED,
        "Buổi đã kết thúc hoặc bị hủy");
    require(!session.getSessionDate().isBefore(getToday()), "Đã qua ngày học");
    require(session.getExtensionCount() < 2, "Đã thêm giờ hai lần");
    int start = session.getEndTime().getHour();
    require(start + extraHours <= CLOSING_TIME.getHour(), "Vượt giờ đóng cửa 21:00");
    Student student = session.getStudent();
    int otherHours = bookedHoursInWeek(student.getId(), session.getSessionDate(), id);
    require(otherHours + session.getHours() + extraHours <= student.getWeeklyHourLimit(),
        "Vượt hạn mức giờ trong tuần");

    long rate = session.getTutor().getHourlyRate();
    long amount = 0;
    for (int hour = start; hour < start + extraHours; hour++) {
      amount += hour < 18 ? rate : rate * 3 / 2;
    }
    int fee = Math.toIntExact(amount);
    extensions.save(new Extension(session, extraHours, fee, getToday()));
    session.setHours(session.getHours() + extraHours);
    session.setExtensionCount(session.getExtensionCount() + 1);
    session.setExtensionFee(Math.addExact(session.getExtensionFee(), fee));
    return Map.of("session", session, "fee", fee, "history", extensions.findBySessionIdOrderById(id));
  }

  @Transactional(isolation = Isolation.SERIALIZABLE)
  public Map<String, Object> complete(Long id, int pointsUsed, Integer actualHours) {
    if (pointsUsed < 0) throw new ApiException(HttpStatus.BAD_REQUEST, "Điểm dùng không được âm");
    TutoringSession session = findSession(id);
    require(session.getStatus() == SessionStatus.CONFIRMED, "Chỉ hoàn thành buổi đã xác nhận");
    require(!session.getSessionDate().isAfter(getToday()), "Chưa đến ngày học");
    int taught = actualHours == null ? session.getHours() : actualHours;
    if (taught < 1 || taught > session.getHours()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Số giờ thực dạy ngoài lịch");
    }

    Student student = session.getStudent();
    long total = ((long) session.getPrice() + session.getExtensionFee()) * taught / session.getHours();
    require(pointsUsed <= total * 3 / 10000, "Vượt trần 30%");
    require(pointsUsed <= student.getPoints(), "Học viên không đủ điểm");
    int paid = Math.toIntExact(total - pointsUsed * 1000L);
    int earned = paid / 10000;
    session.setActualHours(taught);
    session.setPointsUsed(pointsUsed);
    session.setPaidAmount(paid);
    session.setPointsEarned(earned);
    session.setCompletedDate(getToday());
    session.setStatus(SessionStatus.COMPLETED);
    student.setPoints(student.getPoints() - pointsUsed + earned);
    return Map.of("session", session, "studentPoints", student.getPoints());
  }

  public Map<String, Long> report(String from, String to) {
    LocalDate start = parseStrictDate(from, "from");
    LocalDate end = parseStrictDate(to, "to");
    if (start.isAfter(end)) throw new ApiException(HttpStatus.BAD_REQUEST, "Khoảng ngày bị đảo");
    long completed = 0, cancelled = 0, revenue = 0;
    for (TutoringSession session : sessionRepository.findBySessionDateBetween(start, end)) {
      if (session.getStatus() == SessionStatus.COMPLETED) {
        completed++;
        revenue += session.getPaidAmount();
      } else if (session.getStatus() == SessionStatus.CANCELLED) {
        cancelled++;
      }
    }
    long count = completed + cancelled;
    long rate = count == 0 ? 0 : (cancelled * 100 + count / 2) / count;
    return Map.of("completed", completed, "cancelled", cancelled, "cancellationRate", rate, "revenue", revenue);
  }
}
