package com.loanapp.service;

import com.loanapp.dto.CreateUserRequest;
import com.loanapp.dto.UpdateUserRequest;
import com.loanapp.dto.UserResponse;
import com.loanapp.entity.User;
import com.loanapp.exception.DuplicateEmailException;
import com.loanapp.exception.UserNotFoundException;
import com.loanapp.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest createUserRequest) {
        String normalizedEmail = createUserRequest.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        User newUser = new User(
                createUserRequest.name().trim(),
                normalizedEmail,
                createUserRequest.monthlyIncome(),
                createUserRequest.creditScore()
        );
        User persistedUser = userRepository.save(newUser);
        return UserResponse.fromEntity(persistedUser);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long userId) {
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));
        return UserResponse.fromEntity(existingUser);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserResponse::fromEntity)
                .toList();
    }

    @Transactional
    public UserResponse updateUser(Long userId, UpdateUserRequest updateUserRequest) {
        User existingUser = userRepository.findById(userId)
                .orElseThrow(() -> new UserNotFoundException(userId));

        String normalizedEmail = updateUserRequest.email().trim().toLowerCase();
        userRepository.findByEmail(normalizedEmail)
                .filter(otherUser -> !otherUser.getId().equals(userId))
                .ifPresent(otherUser -> {
                    throw new DuplicateEmailException(normalizedEmail);
                });

        existingUser.setName(updateUserRequest.name().trim());
        existingUser.setEmail(normalizedEmail);
        existingUser.setMonthlyIncome(updateUserRequest.monthlyIncome());
        existingUser.setCreditScore(updateUserRequest.creditScore());

        User updatedUser = userRepository.save(existingUser);
        return UserResponse.fromEntity(updatedUser);
    }

    @Transactional
    public void deleteUser(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        userRepository.deleteById(userId);
    }
}
