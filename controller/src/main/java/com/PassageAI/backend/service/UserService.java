package com.PassageAI.backend.service;

import com.PassageAI.backend.dto.UserResponse;
import com.PassageAI.backend.entity.User;
import com.PassageAI.backend.exception.ResourceNotFoundException;
import com.PassageAI.backend.repository.UserRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserResponse.from(user);
    }
}
