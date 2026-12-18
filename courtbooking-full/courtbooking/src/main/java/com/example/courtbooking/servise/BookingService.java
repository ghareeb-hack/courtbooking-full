package com.example.courtbooking.servise;

import com.example.courtbooking.DTO.TimeSlotDto;
import com.example.courtbooking.model.Booking;
import com.example.courtbooking.model.Court;
import com.example.courtbooking.model.User;
import com.example.courtbooking.repository.BookingRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {

    private static final String CONFIRMED = "CONFIRMED";
    private static final String CANCELLED = "CANCELLED";
    private static final int CANCEL_WINDOW_HOURS = 2;

    private final BookingRepository bookingRepository;
    private final CourtService courtService;
    private final UserService userService;
    private final LogService logService;

    public BookingService(BookingRepository bookingRepository,
                          CourtService courtService,
                          UserService userService,
                          LogService logService) {
        this.bookingRepository = bookingRepository;
        this.courtService = courtService;
        this.userService = userService;
        this.logService = logService;
    }

    // ---------- Reading ----------

    public List<TimeSlotDto> getSlots(Court court, LocalDate date) {
        List<Booking> taken = bookingRepository
                .findByCourtIdAndBookingDateAndStatus(court.getId(), date, CONFIRMED);
        List<TimeSlotDto> slots = new ArrayList<>();
        for (int h = court.getOpenHour(); h < court.getCloseHour(); h++) {
            String status = "AVAILABLE";
            if (isPast(date, h)) {
                status = "PAST";
            } else if (overlaps(taken, h, h + 1)) {
                status = "BOOKED";
            }
            slots.add(new TimeSlotDto(h, String.format("%02d:00 - %02d:00", h, h + 1), status));
        }
        return slots;
    }

    public List<Booking> getUserBookings(Long userId) {
        return bookingRepository.findByUserIdOrderByBookingDateDescStartHourDesc(userId);
    }

    public List<Booking> getUpcomingBookings(Long userId) {
        return bookingRepository
                .findByUserIdAndStatusOrderByBookingDateAscStartHourAsc(userId, CONFIRMED).stream()
                .filter(b -> !isPast(b.getBookingDate(), b.getStartHour()))
                .toList();
    }

    public List<Booking> getAllBookings() {
        return bookingRepository.findAllByOrderByBookingDateDescStartHourDesc();
    }

    public long countUserBookings(Long userId) {
        return bookingRepository.countByUserId(userId);
    }

    public long countTodayBookings() {
        return bookingRepository.countByBookingDateAndStatus(LocalDate.now(), CONFIRMED);
    }

    // ---------- User actions ----------

    public Booking book(Long userId, Long courtId, LocalDate date, int startHour, int durationHours) {
        User user = userService.getUser(userId);
        Court court = courtService.getCourt(courtId);
        int endHour = startHour + durationHours;

        if (!"ACTIVE".equals(court.getStatus())) {
            throw new IllegalArgumentException("This court is under maintenance");
        }
        if (startHour < court.getOpenHour() || endHour > court.getCloseHour()) {
            throw new IllegalArgumentException("Selected time is outside the court's opening hours ("
                    + court.getHoursLabel() + ")");
        }
        if (isPast(date, startHour)) {
            throw new IllegalArgumentException("You cannot book a time in the past");
        }

        // Double-booking checks (service layer)
        List<Booking> courtBookings = bookingRepository
                .findByCourtIdAndBookingDateAndStatus(courtId, date, CONFIRMED);
        if (overlaps(courtBookings, startHour, endHour)) {
            throw new IllegalArgumentException("One or more of the selected hours are already booked");
        }
        List<Booking> userBookings = bookingRepository
                .findByUserIdAndBookingDateAndStatus(userId, date, CONFIRMED);
        if (overlaps(userBookings, startHour, endHour)) {
            throw new IllegalArgumentException("You already have another booking at this time");
        }

        Booking booking = new Booking();
        booking.setUser(user);
        booking.setCourt(court);
        booking.setBookingDate(date);
        booking.setStartHour(startHour);
        booking.setEndHour(endHour);
        booking.setTotalPrice(court.getPricePerHour() * durationHours);
        booking.setStatus(CONFIRMED);
        Booking saved = bookingRepository.save(booking);

        logService.log(userId, "CREATE_BOOKING", describe(saved));
        return saved;
    }

    public void cancelByUser(Long userId, Long bookingId) {
        Booking booking = getBooking(bookingId);
        if (!booking.getUser().getId().equals(userId)) {
            throw new IllegalArgumentException("Booking not found");
        }
        if (!CONFIRMED.equals(booking.getStatus())) {
            throw new IllegalArgumentException("This booking is already cancelled");
        }
        LocalDateTime start = booking.getBookingDate().atTime(booking.getStartHour(), 0);
        if (LocalDateTime.now().plusHours(CANCEL_WINDOW_HOURS).isAfter(start)) {
            throw new IllegalArgumentException("Bookings can only be cancelled at least "
                    + CANCEL_WINDOW_HOURS + " hours before they start");
        }
        booking.setStatus(CANCELLED);
        bookingRepository.save(booking);
        logService.log(userId, "CANCEL_BOOKING", describe(booking));
    }

    // ---------- Admin actions ----------

    public void cancelByAdmin(Long adminId, Long bookingId) {
        Booking booking = getBooking(bookingId);
        if (!CONFIRMED.equals(booking.getStatus())) {
            throw new IllegalArgumentException("This booking is already cancelled");
        }
        booking.setStatus(CANCELLED);
        bookingRepository.save(booking);
        logService.log(adminId, "CANCEL_BOOKING", "Admin cancelled: " + describe(booking));
    }

    public void confirmByAdmin(Long adminId, Long bookingId) {
        Booking booking = getBooking(bookingId);
        if (CONFIRMED.equals(booking.getStatus())) {
            throw new IllegalArgumentException("This booking is already confirmed");
        }
        List<Booking> courtBookings = bookingRepository.findByCourtIdAndBookingDateAndStatus(
                booking.getCourt().getId(), booking.getBookingDate(), CONFIRMED);
        if (overlaps(courtBookings, booking.getStartHour(), booking.getEndHour())) {
            throw new IllegalArgumentException("Cannot confirm: that time is now booked by someone else");
        }
        booking.setStatus(CONFIRMED);
        bookingRepository.save(booking);
        logService.log(adminId, "CONFIRM_BOOKING", "Admin confirmed: " + describe(booking));
    }

    // ---------- Helpers ----------

    private Booking getBooking(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Booking not found"));
    }

    // true if any booking in the list overlaps the range [startHour, endHour)
    private boolean overlaps(List<Booking> bookings, int startHour, int endHour) {
        for (Booking b : bookings) {
            if (b.getStartHour() < endHour && b.getEndHour() > startHour) {
                return true;
            }
        }
        return false;
    }

    private boolean isPast(LocalDate date, int hour) {
        return date.atTime(hour, 0).isBefore(LocalDateTime.now());
    }

    private String describe(Booking b) {
        return b.getCourt().getName() + " on " + b.getBookingDate() + " " + b.getTimeLabel();
    }
}
