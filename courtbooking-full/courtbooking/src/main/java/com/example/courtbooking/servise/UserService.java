package com.example.courtbooking.servise;

import com.example.courtbooking.DTO.ProfileUpdateForm;
import com.example.courtbooking.DTO.RegisterForm;
import com.example.courtbooking.model.User;
import com.example.courtbooking.repository.UserRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final LogService logService;
    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService(UserRepository userRepository, LogService logService) {
        this.userRepository = userRepository;
        this.logService = logService;
    }

    public User register(RegisterForm form) {
        String email = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }
        User user = new User();
        user.setName(form.getName().trim());
        user.setEmail(email);
        user.setPhone(form.getPhone().trim());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRole("USER");
        User saved = userRepository.save(user);
        logService.log(saved.getId(), "REGISTER", "New account created for " + email);
        return saved;
    }

    public Optional<User> authenticate(String email, String rawPassword) {
        return userRepository.findByEmail(email.trim().toLowerCase())
                .filter(u -> passwordEncoder.matches(rawPassword, u.getPassword()));
    }

    public User getUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
    }

    public User updateProfile(Long userId, ProfileUpdateForm form) {
        User user = getUser(userId);
        String email = form.getEmail().trim().toLowerCase();
        if (!email.equals(user.getEmail()) && userRepository.existsByEmail(email)) {
            throw new IllegalArgumentException("Email is already registered");
        }
        user.setName(form.getName().trim());
        user.setEmail(email);
        user.setPhone(form.getPhone().trim());
        User saved = userRepository.save(user);
        logService.log(userId, "UPDATE_PROFILE", "Profile details updated");
        return saved;
    }
}
