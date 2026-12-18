package com.example.courtbooking.DTO;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public class BookingRequest {

    @NotBlank(message = "Date is required")
    @Pattern(regexp = "^\\d{4}-\\d{2}-\\d{2}$", message = "Date must look like 2026-12-31")
    private String bookingDate;

    @NotNull(message = "Please choose a start time")
    @Min(value = 0, message = "Invalid start time")
    @Max(value = 23, message = "Invalid start time")
    private Integer startHour;

    @NotNull(message = "Duration is required")
    @Min(value = 1, message = "Duration must be 1 to 3 hours")
    @Max(value = 3, message = "Duration must be 1 to 3 hours")
    private Integer durationHours = 1;

    public String getBookingDate() { return bookingDate; }
    public void setBookingDate(String bookingDate) { this.bookingDate = bookingDate; }

    public Integer getStartHour() { return startHour; }
    public void setStartHour(Integer startHour) { this.startHour = startHour; }

    public Integer getDurationHours() { return durationHours; }
    public void setDurationHours(Integer durationHours) { this.durationHours = durationHours; }
}
