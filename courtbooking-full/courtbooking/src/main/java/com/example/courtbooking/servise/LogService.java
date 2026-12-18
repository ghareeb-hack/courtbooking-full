package com.example.courtbooking.servise;

import com.example.courtbooking.model.OperationLog;
import com.example.courtbooking.model.User;
import com.example.courtbooking.repository.OperationLogRepository;
import com.example.courtbooking.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LogService {

    private final OperationLogRepository logRepository;
    private final UserRepository userRepository;

    public LogService(OperationLogRepository logRepository, UserRepository userRepository) {
        this.logRepository = logRepository;
        this.userRepository = userRepository;
    }

    public void log(Long userId, String actionType, String description) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        if (description != null && description.length() > 255) {
            description = description.substring(0, 255);
        }
        OperationLog entry = new OperationLog();
        entry.setUser(user);
        entry.setActionType(actionType);
        entry.setDescription(description);
        logRepository.save(entry);
    }

    public List<OperationLog> getUserLogs(Long userId) {
        return logRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    public List<OperationLog> getAllLogs() {
        return logRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<OperationLog> getRecentLogs() {
        List<OperationLog> all = logRepository.findAllByOrderByCreatedAtDesc();
        return all.size() > 5 ? all.subList(0, 5) : all;
    }
}
