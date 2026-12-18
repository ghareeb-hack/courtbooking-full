package com.example.courtbooking.DTO;

// One hour of a court on a given date: status is AVAILABLE, BOOKED or PAST
public class TimeSlotDto {

    private final int hour;
    private final String label;
    private final String status;

    public TimeSlotDto(int hour, String label, String status) {
        this.hour = hour;
        this.label = label;
        this.status = status;
    }

    public int getHour() { return hour; }
    public String getLabel() { return label; }
    public String getStatus() { return status; }
}
