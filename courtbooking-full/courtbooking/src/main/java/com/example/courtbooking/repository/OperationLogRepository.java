package com.example.courtbooking.repository;

import com.example.courtbooking.model.OperationLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface OperationLogRepository extends JpaRepository<OperationLog, Long> {

    List<OperationLog> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<OperationLog> findAllByOrderByCreatedAtDesc();
}
