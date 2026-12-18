package com.tutorhub.repository;

import com.tutorhub.model.Extension;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ExtensionRepository extends JpaRepository<Extension, Long> {
  List<Extension> findBySessionIdOrderById(Long sessionId);
}
