package com.example.courtbooking.DTO;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CourtForm {

    private Long id;

    @NotBlank(message = "Court name is required")
    @Size(min = 2, max = 50, message = "Name must be 2-50 characters")
    private String name;

    @NotBlank(message = "Location is required")
    @Size(max = 100, message = "Location must be at most 100 characters")
    private String location;

    @NotNull(message = "Hourly rate is required")
    @DecimalMin(value = "0.01", message = "Hourly rate must be greater than 0")
    private Double pricePerHour;

    @NotNull(message = "Opening hour is required")
    @Min(value = 0, message = "Opening hour must be 0-23")
    @Max(value = 23, message = "Opening hour must be 0-23")
    private Integer openHour;

    @NotNull(message = "Closing hour is required")
    @Min(value = 1, message = "Closing hour must be 1-24")
    @Max(value = 24, message = "Closing hour must be 1-24")
    private Integer closeHour;

    @NotBlank(message = "Status is required")
    @Pattern(regexp = "ACTIVE|MAINTENANCE", message = "Status must be ACTIVE or MAINTENANCE")
    private String status = "ACTIVE";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public Double getPricePerHour() { return pricePerHour; }
    public void setPricePerHour(Double pricePerHour) { this.pricePerHour = pricePerHour; }

    public Integer getOpenHour() { return openHour; }
    public void setOpenHour(Integer openHour) { this.openHour = openHour; }

    public Integer getCloseHour() { return closeHour; }
    public void setCloseHour(Integer closeHour) { this.closeHour = closeHour; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
