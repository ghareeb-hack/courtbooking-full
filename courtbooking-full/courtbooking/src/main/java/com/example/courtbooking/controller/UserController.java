package com.example.courtbooking.controller;

import com.example.courtbooking.DTO.BookingRequest;
import com.example.courtbooking.DTO.ProfileUpdateForm;
import com.example.courtbooking.DTO.SessionUserContext;
import com.example.courtbooking.model.Court;
import com.example.courtbooking.model.User;
import com.example.courtbooking.servise.BookingService;
import com.example.courtbooking.servise.CourtService;
import com.example.courtbooking.servise.LogService;
import com.example.courtbooking.servise.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

@Controller
@RequestMapping("/user")
public class UserController {

    private final SessionUserContext sessionUserContext;
    private final CourtService courtService;
    private final BookingService bookingService;
    private final UserService userService;
    private final LogService logService;

    public UserController(SessionUserContext sessionUserContext,
                          CourtService courtService,
                          BookingService bookingService,
                          UserService userService,
                          LogService logService) {
        this.sessionUserContext = sessionUserContext;
        this.courtService = courtService;
        this.bookingService = bookingService;
        this.userService = userService;
        this.logService = logService;
    }

    // Returns a redirect if the visitor is not a logged-in USER, otherwise null
    private String guard() {
        if (!sessionUserContext.isLoggedIn()) {
            return "redirect:/login";
        }
        if (!sessionUserContext.isUser()) {
            return "redirect:/";
        }
        return null;
    }

    // ---------- Home ----------

    @GetMapping("/home")
    public String home(@RequestParam(required = false) String keyword,
                       @RequestParam(required = false) Double maxPrice,
                       @RequestParam(required = false) Integer hour,
                       Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        model.addAttribute("courts", courtService.searchActiveCourts(keyword, maxPrice, hour));
        model.addAttribute("upcoming", bookingService.getUpcomingBookings(sessionUserContext.getId()));
        model.addAttribute("keyword", keyword);
        model.addAttribute("maxPrice", maxPrice);
        model.addAttribute("hour", hour);
        return "user/home";
    }

    // ---------- Book a court ----------

    @GetMapping("/book/{courtId}")
    public String bookPage(@PathVariable Long courtId,
                           @RequestParam(required = false) String date,
                           Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        Court court = findBookableCourt(courtId);
        if (court == null) return "redirect:/user/home";

        LocalDate chosenDate = parseDate(date);
        BookingRequest request = new BookingRequest();
        request.setBookingDate(chosenDate.toString());
        model.addAttribute("bookingRequest", request);
        return showBookPage(court, chosenDate, model);
    }

    @PostMapping("/book/{courtId}")
    public String book(@PathVariable Long courtId,
                       @Valid @ModelAttribute("bookingRequest") BookingRequest request,
                       BindingResult result,
                       Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        Court court = findBookableCourt(courtId);
        if (court == null) return "redirect:/user/home";

        LocalDate chosenDate = parseDate(request.getBookingDate());
        request.setBookingDate(chosenDate.toString());

        if (result.hasErrors()) {
            model.addAttribute("error", result.getAllErrors().get(0).getDefaultMessage());
            return showBookPage(court, chosenDate, model);
        }
        try {
            bookingService.book(sessionUserContext.getId(), courtId, chosenDate,
                    request.getStartHour(), request.getDurationHours());
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return showBookPage(court, chosenDate, model);
        }
        return "redirect:/user/bookings?booked";
    }

    private String showBookPage(Court court, LocalDate date, Model model) {
        model.addAttribute("court", court);
        model.addAttribute("dateText", date.toString());
        model.addAttribute("todayText", LocalDate.now().toString());
        model.addAttribute("slots", bookingService.getSlots(court, date));
        return "user/book";
    }

    // Returns the court only if it exists and is ACTIVE, otherwise null
    private Court findBookableCourt(Long courtId) {
        try {
            Court court = courtService.getCourt(courtId);
            return "ACTIVE".equals(court.getStatus()) ? court : null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    // Falls back to today if the text is missing or not a valid date
    private LocalDate parseDate(String text) {
        if (text == null || text.isBlank()) return LocalDate.now();
        try {
            return LocalDate.parse(text);
        } catch (DateTimeParseException e) {
            return LocalDate.now();
        }
    }

    // ---------- My bookings ----------

    @GetMapping("/bookings")
    public String myBookings(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;
        return showBookings(model);
    }

    @PostMapping("/bookings/cancel/{id}")
    public String cancelBooking(@PathVariable Long id, Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        try {
            bookingService.cancelByUser(sessionUserContext.getId(), id);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return showBookings(model);
        }
        return "redirect:/user/bookings?cancelled";
    }

    private String showBookings(Model model) {
        model.addAttribute("bookings", bookingService.getUserBookings(sessionUserContext.getId()));
        return "user/my-bookings";
    }

    // ---------- Profile ----------

    @GetMapping("/profile")
    public String profile(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        User account = userService.getUser(sessionUserContext.getId());
        ProfileUpdateForm form = new ProfileUpdateForm();
        form.setName(account.getName());
        form.setEmail(account.getEmail());
        form.setPhone(account.getPhone());
        model.addAttribute("profileForm", form);
        return showProfile(model);
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult result,
                                Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        if (result.hasErrors()) {
            return showProfile(model);
        }
        try {
            User updated = userService.updateProfile(sessionUserContext.getId(), form);
            sessionUserContext.login(updated); // keep the session bean in sync
        } catch (IllegalArgumentException e) {
            result.rejectValue("email", "duplicate", e.getMessage());
            return showProfile(model);
        }
        return "redirect:/user/profile?updated";
    }

    private String showProfile(Model model) {
        Long userId = sessionUserContext.getId();
        model.addAttribute("account", userService.getUser(userId));
        model.addAttribute("bookingCount", bookingService.countUserBookings(userId));
        model.addAttribute("logs", logService.getUserLogs(userId));
        return "user/profile";
    }
}
