package com.example.courtbooking.DTO;

import com.example.courtbooking.model.User;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

import java.io.Serializable;

@Component
@SessionScope
public class SessionUserContext implements Serializable {

    private Long id;
    private String name;
    private String email;
    private String role;

    public void login(User user) {
        this.id = user.getId();
        this.name = user.getName();
        this.email = user.getEmail();
        this.role = user.getRole();
    }

    public void logout() {
        this.id = null;
        this.name = null;
        this.email = null;
        this.role = null;
    }

    public boolean isLoggedIn() {
        return id != null;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }

    public boolean isUser() {
        return "USER".equals(role);
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getRole() { return role; }
}
