package com.example.courtbooking.controller;

import com.example.courtbooking.DTO.AuthRequestContext;
import com.example.courtbooking.DTO.RegisterForm;
import com.example.courtbooking.DTO.SessionUserContext;
import com.example.courtbooking.model.User;
import com.example.courtbooking.servise.LogService;
import com.example.courtbooking.servise.UserService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Optional;

@Controller
public class AuthController {

    private final UserService userService;
    private final SessionUserContext sessionUserContext;
    private final AuthRequestContext authRequestContext;
    private final LogService logService;

    public AuthController(UserService userService,
                          SessionUserContext sessionUserContext,
                          AuthRequestContext authRequestContext,
                          LogService logService) {
        this.userService = userService;
        this.sessionUserContext = sessionUserContext;
        this.authRequestContext = authRequestContext;
        this.logService = logService;
    }

    @GetMapping("/")
    public String index() {
        if (!sessionUserContext.isLoggedIn()) {
            return "redirect:/login";
        }
        return sessionUserContext.isAdmin() ? "redirect:/admin/home" : "redirect:/user/home";
    }

    @GetMapping("/login")
    public String loginPage(@CookieValue(value = "rememberedEmail", required = false) String rememberedEmail,
                            Model model) {
        if (sessionUserContext.isLoggedIn()) {
            return "redirect:/";
        }
        RegisterForm form = new RegisterForm();
        if (rememberedEmail != null && !rememberedEmail.isEmpty()) {
            form.setEmail(rememberedEmail);
        }
        model.addAttribute("loginDto", form);
        model.addAttribute("requestId", authRequestContext.getRequestId());
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@ModelAttribute("loginDto") RegisterForm form,
                        BindingResult result,
                        @RequestParam(required = false) String rememberMe,
                        HttpServletResponse response,
                        Model model) {
        if (form.getEmail() == null || form.getEmail().isBlank()) {
            result.rejectValue("email", "required", "Email is required");
        }
        if (form.getPassword() == null || form.getPassword().isBlank()) {
            result.rejectValue("password", "required", "Password is required");
        }
        if (result.hasErrors()) {
            model.addAttribute("requestId", authRequestContext.getRequestId());
            return "auth/login";
        }

        Optional<User> userOpt = userService.authenticate(form.getEmail(), form.getPassword());
        if (userOpt.isEmpty()) {
            model.addAttribute("error", "Invalid email or password");
            model.addAttribute("requestId", authRequestContext.getRequestId());
            return "auth/login";
        }

        User user = userOpt.get();
        sessionUserContext.login(user);
        logService.log(user.getId(), "LOGIN", "Logged in as " + user.getRole());

        // Cookie bonus: Remember my email
        if (rememberMe != null) {
            Cookie cookie = new Cookie("rememberedEmail", user.getEmail());
            cookie.setMaxAge(7 * 24 * 60 * 60);
            cookie.setHttpOnly(true);
            cookie.setPath("/");
            response.addCookie(cookie);
        } else {
            Cookie cookie = new Cookie("rememberedEmail", "");
            cookie.setMaxAge(0);
            cookie.setPath("/");
            response.addCookie(cookie);
        }

        return sessionUserContext.isAdmin() ? "redirect:/admin/home" : "redirect:/user/home";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        if (sessionUserContext.isLoggedIn()) {
            return "redirect:/";
        }
        model.addAttribute("registerForm", new RegisterForm());
        model.addAttribute("requestId", authRequestContext.getRequestId());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerForm") RegisterForm form,
                           BindingResult result,
                           Model model) {
        if (result.hasErrors()) {
            model.addAttribute("requestId", authRequestContext.getRequestId());
            return "auth/register";
        }
        try {
            userService.register(form);
        } catch (IllegalArgumentException e) {
            result.rejectValue("email", "duplicate", e.getMessage());
            model.addAttribute("requestId", authRequestContext.getRequestId());
            return "auth/register";
        }
        return "redirect:/login?registered";
    }

    @PostMapping("/logout")
    public String logout(HttpServletRequest request) {
        sessionUserContext.logout();
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        return "redirect:/login?logout";
    }
}
