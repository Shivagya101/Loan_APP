package com.loanapp.service;

import com.loanapp.dto.UserRequest;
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
    public UserResponse createUser(UserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        User newUser = new User(
                request.name().trim(),
                normalizedEmail,
                request.monthlyIncome(),
                request.creditScore()
        );
        User persisted = userRepository.save(newUser);
        return UserResponse.from(persisted);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User found = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return UserResponse.from(found);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers() {
        return userRepository.findAll()
                .stream()
                .map(UserResponse::from)
                .toList();
    }

    @Transactional
    public UserResponse updateUser(Long id, UserRequest request) {
        User existing = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        String normalizedEmail = request.email().trim().toLowerCase();
        userRepository.findByEmail(normalizedEmail)
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new DuplicateEmailException(normalizedEmail);
                });

        existing.setName(request.name().trim());
        existing.setEmail(normalizedEmail);
        existing.setMonthlyIncome(request.monthlyIncome());
        existing.setCreditScore(request.creditScore());

        User saved = userRepository.save(existing);
        return UserResponse.from(saved);
    }

    @Transactional
    public void deleteUser(Long id) {
        if (!userRepository.existsById(id)) {
            throw new UserNotFoundException(id);
        }
        userRepository.deleteById(id);
    }
}
