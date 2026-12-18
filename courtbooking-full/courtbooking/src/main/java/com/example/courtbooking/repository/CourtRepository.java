package com.example.courtbooking.repository;

import com.example.courtbooking.model.Court;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CourtRepository extends JpaRepository<Court, Long> {
    List<Court> findByStatus(String status);
}
