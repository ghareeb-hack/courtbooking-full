package com.example.courtbooking.model;

import jakarta.persistence.*;

@Entity
@Table(name = "courts")
public class Court {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String name;

    @Column(nullable = false, length = 100)
    private String location;

    @Column(nullable = false)
    private double pricePerHour;

    @Column(nullable = false)
    private int openHour;

    @Column(nullable = false)
    private int closeHour;

    @Column(nullable = false, length = 20)
    private String status = "ACTIVE"; // "ACTIVE" or "MAINTENANCE"

    // Used by the templates, e.g. "08:00 - 22:00"
    public String getHoursLabel() {
        return String.format("%02d:00 - %02d:00", openHour, closeHour);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public double getPricePerHour() { return pricePerHour; }
    public void setPricePerHour(double pricePerHour) { this.pricePerHour = pricePerHour; }

    public int getOpenHour() { return openHour; }
    public void setOpenHour(int openHour) { this.openHour = openHour; }

    public int getCloseHour() { return closeHour; }
    public void setCloseHour(int closeHour) { this.closeHour = closeHour; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
