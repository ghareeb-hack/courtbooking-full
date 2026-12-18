package com.example.courtbooking.servise;

import com.example.courtbooking.DTO.CourtForm;
import com.example.courtbooking.model.Court;
import com.example.courtbooking.repository.CourtRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CourtService {

    private final CourtRepository courtRepository;
    private final LogService logService;

    public CourtService(CourtRepository courtRepository, LogService logService) {
        this.courtRepository = courtRepository;
        this.logService = logService;
    }

    public List<Court> getAllCourts() {
        return courtRepository.findAll();
    }

    public long countCourts() {
        return courtRepository.count();
    }

    public Court getCourt(Long id) {
        return courtRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Court not found"));
    }

    // Active courts only, with optional filters (null or blank means "no filter")
    public List<Court> searchActiveCourts(String keyword, Double maxPrice, Integer hour) {
        return courtRepository.findByStatus("ACTIVE").stream()
                .filter(c -> keyword == null || keyword.isBlank()
                        || c.getName().toLowerCase().contains(keyword.trim().toLowerCase())
                        || c.getLocation().toLowerCase().contains(keyword.trim().toLowerCase()))
                .filter(c -> maxPrice == null || c.getPricePerHour() <= maxPrice)
                .filter(c -> hour == null || (c.getOpenHour() <= hour && hour < c.getCloseHour()))
                .toList();
    }

    public CourtForm getCourtForm(Long id) {
        Court court = getCourt(id);
        CourtForm form = new CourtForm();
        form.setId(court.getId());
        form.setName(court.getName());
        form.setLocation(court.getLocation());
        form.setPricePerHour(court.getPricePerHour());
        form.setOpenHour(court.getOpenHour());
        form.setCloseHour(court.getCloseHour());
        form.setStatus(court.getStatus());
        return form;
    }

    public Court save(CourtForm form, Long adminId) {
        if (form.getCloseHour() <= form.getOpenHour()) {
            throw new IllegalArgumentException("Closing hour must be after opening hour");
        }
        boolean isNew = form.getId() == null;
        Court court = isNew ? new Court() : getCourt(form.getId());
        court.setName(form.getName().trim());
        court.setLocation(form.getLocation().trim());
        court.setPricePerHour(form.getPricePerHour());
        court.setOpenHour(form.getOpenHour());
        court.setCloseHour(form.getCloseHour());
        court.setStatus(form.getStatus());
        Court saved = courtRepository.save(court);
        logService.log(adminId, isNew ? "ADD_COURT" : "EDIT_COURT",
                "Court '" + saved.getName() + "' at " + saved.getLocation() + " (" + saved.getStatus() + ")");
        return saved;
    }

    public void toggleStatus(Long id, Long adminId) {
        Court court = getCourt(id);
        court.setStatus("ACTIVE".equals(court.getStatus()) ? "MAINTENANCE" : "ACTIVE");
        courtRepository.save(court);
        logService.log(adminId, "EDIT_COURT",
                "Court '" + court.getName() + "' set to " + court.getStatus());
    }
}
