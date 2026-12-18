package com.example.courtbooking.repository;

import com.example.courtbooking.model.Booking;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    List<Booking> findByUserIdOrderByBookingDateDescStartHourDesc(Long userId);

    List<Booking> findByUserIdAndStatusOrderByBookingDateAscStartHourAsc(Long userId, String status);

    List<Booking> findAllByOrderByBookingDateDescStartHourDesc();

    List<Booking> findByCourtIdAndBookingDateAndStatus(Long courtId, LocalDate bookingDate, String status);

    List<Booking> findByUserIdAndBookingDateAndStatus(Long userId, LocalDate bookingDate, String status);

    long countByUserId(Long userId);

    long countByBookingDateAndStatus(LocalDate bookingDate, String status);
}
