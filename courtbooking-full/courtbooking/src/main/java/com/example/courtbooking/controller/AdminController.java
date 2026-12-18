package com.example.courtbooking.controller;

import com.example.courtbooking.DTO.CourtForm;
import com.example.courtbooking.DTO.ProfileUpdateForm;
import com.example.courtbooking.DTO.SessionUserContext;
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

@Controller
@RequestMapping("/admin")
public class AdminController {

    private final SessionUserContext sessionUserContext;
    private final CourtService courtService;
    private final BookingService bookingService;
    private final UserService userService;
    private final LogService logService;

    public AdminController(SessionUserContext sessionUserContext,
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

    // Returns a redirect if the visitor is not a logged-in ADMIN, otherwise null
    private String guard() {
        if (!sessionUserContext.isLoggedIn()) {
            return "redirect:/login";
        }
        if (!sessionUserContext.isAdmin()) {
            return "redirect:/";
        }
        return null;
    }

    // ---------- Dashboard ----------

    @GetMapping("/home")
    public String home(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        model.addAttribute("totalCourts", courtService.countCourts());
        model.addAttribute("todayBookings", bookingService.countTodayBookings());
        model.addAttribute("recentLogs", logService.getRecentLogs());
        return "admin/home";
    }

    // ---------- Courts ----------

    @GetMapping("/courts")
    public String courts(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        model.addAttribute("courts", courtService.getAllCourts());
        return "admin/courts";
    }

    @GetMapping("/courts/new")
    public String newCourt(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        CourtForm form = new CourtForm();
        form.setOpenHour(8);
        form.setCloseHour(22);
        model.addAttribute("courtForm", form);
        return "admin/court-form";
    }

    @GetMapping("/courts/edit/{id}")
    public String editCourt(@PathVariable Long id, Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        try {
            model.addAttribute("courtForm", courtService.getCourtForm(id));
        } catch (IllegalArgumentException e) {
            return "redirect:/admin/courts";
        }
        return "admin/court-form";
    }

    @PostMapping("/courts/save")
    public String saveCourt(@Valid @ModelAttribute("courtForm") CourtForm form,
                            BindingResult result) {
        String redirect = guard();
        if (redirect != null) return redirect;

        if (result.hasErrors()) {
            return "admin/court-form";
        }
        try {
            courtService.save(form, sessionUserContext.getId());
        } catch (IllegalArgumentException e) {
            result.rejectValue("closeHour", "invalid", e.getMessage());
            return "admin/court-form";
        }
        return "redirect:/admin/courts?saved";
    }

    @PostMapping("/courts/status/{id}")
    public String toggleCourtStatus(@PathVariable Long id) {
        String redirect = guard();
        if (redirect != null) return redirect;

        try {
            courtService.toggleStatus(id, sessionUserContext.getId());
        } catch (IllegalArgumentException e) {
            // court no longer exists: just show the list again
        }
        return "redirect:/admin/courts?saved";
    }

    // ---------- Bookings ----------

    @GetMapping("/bookings")
    public String bookings(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;
        return showBookings(model);
    }

    @PostMapping("/bookings/cancel/{id}")
    public String cancelBooking(@PathVariable Long id, Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        try {
            bookingService.cancelByAdmin(sessionUserContext.getId(), id);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return showBookings(model);
        }
        return "redirect:/admin/bookings?updated";
    }

    @PostMapping("/bookings/confirm/{id}")
    public String confirmBooking(@PathVariable Long id, Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        try {
            bookingService.confirmByAdmin(sessionUserContext.getId(), id);
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return showBookings(model);
        }
        return "redirect:/admin/bookings?updated";
    }

    private String showBookings(Model model) {
        model.addAttribute("bookings", bookingService.getAllBookings());
        return "admin/bookings";
    }

    // ---------- Logs ----------

    @GetMapping("/logs")
    public String logs(Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        model.addAttribute("logs", logService.getAllLogs());
        return "admin/logs";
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
        model.addAttribute("account", account);
        return "admin/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult result,
                                Model model) {
        String redirect = guard();
        if (redirect != null) return redirect;

        if (!result.hasErrors()) {
            try {
                User updated = userService.updateProfile(sessionUserContext.getId(), form);
                sessionUserContext.login(updated); // keep the session bean in sync
                return "redirect:/admin/profile?updated";
            } catch (IllegalArgumentException e) {
                result.rejectValue("email", "duplicate", e.getMessage());
            }
        }
        model.addAttribute("account", userService.getUser(sessionUserContext.getId()));
        return "admin/profile";
    }
}
