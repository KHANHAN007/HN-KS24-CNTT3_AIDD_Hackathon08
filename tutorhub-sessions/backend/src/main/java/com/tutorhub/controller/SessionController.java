package com.tutorhub.controller;

import com.tutorhub.dto.CreateSessionRequest;
import com.tutorhub.model.TutoringSession;
import com.tutorhub.service.SessionService;
import java.util.List;
import com.tutorhub.exception.ApiException;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sessions")
public class SessionController {
  private final SessionService sessionService;

  public SessionController(SessionService sessionService) {
    this.sessionService = sessionService;
  }

  @GetMapping
  public Map<String, List<TutoringSession>> listSessions(@RequestParam(required = false) String status,
      @RequestParam(required = false) String studentId) {
    return Map.of("sessions", sessionService.listSessions(status, studentId));
  }

  @PostMapping("/{id}/confirm")
  public Map<String, TutoringSession> confirm(@PathVariable Long id) {
    return Map.of("session", sessionService.confirm(id));
  }

  @PostMapping
  public ResponseEntity<Map<String, TutoringSession>> createSession(@RequestBody CreateSessionRequest request) {
    TutoringSession created = sessionService.createSession(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("session", created));
  }

  @GetMapping("/{id}")
  public Map<String, Object> detail(@PathVariable Long id) {
    return sessionService.detail(id);
  }

  private Integer integer(JsonNode body, String key, Integer fallback) {
    if (body == null || (body.isObject() && !body.has(key))) return fallback;
    JsonNode value = body.get(key);
    if (value == null || !value.isIntegralNumber() || !value.canConvertToInt()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, key + " phải là số nguyên");
    }
    return value.intValue();
  }

  @PostMapping("/{id}/extend")
  public Map<String, Object> extend(@PathVariable Long id, @RequestBody JsonNode body) {
    return sessionService.extend(id, integer(body, "extraHours", 0));
  }

  @PostMapping("/{id}/complete")
  public Map<String, Object> complete(@PathVariable Long id, @RequestBody(required = false) JsonNode body) {
    return sessionService.complete(id, integer(body, "pointsUsed", 0), integer(body, "actualHours", null));
  }

  @GetMapping("/report")
  public Map<String, Long> report(@RequestParam(required = false) String from,
                                  @RequestParam(required = false) String to) {
    return sessionService.report(from, to);
  }
}
