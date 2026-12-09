package com.loanapp.service;

import com.loanapp.dto.CreateUserRequest;
import com.loanapp.dto.UpdateUserRequest;
import com.loanapp.dto.UserResponse;
import com.loanapp.entity.User;
import com.loanapp.exception.DuplicateEmailException;
import com.loanapp.exception.UserNotFoundException;
import com.loanapp.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    @DisplayName("createUser: normalizes email/name and persists new user")
    void createUser_normalizesEmailAndSavesUser() {
        CreateUserRequest request = new CreateUserRequest(
                "  Alice Sharma  ",
                "  Alice.Sharma@Example.COM ",
                new BigDecimal("95000.00"),
                790
        );

        when(userRepository.existsByEmail("alice.sharma@example.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse response = userService.createUser(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());

        User savedEntity = userCaptor.getValue();
        assertThat(savedEntity.getName()).isEqualTo("Alice Sharma");
        assertThat(savedEntity.getEmail()).isEqualTo("alice.sharma@example.com");
        assertThat(savedEntity.getMonthlyIncome()).isEqualByComparingTo("95000.00");
        assertThat(savedEntity.getCreditScore()).isEqualTo(790);

        assertThat(response.name()).isEqualTo("Alice Sharma");
        assertThat(response.email()).isEqualTo("alice.sharma@example.com");
        assertThat(response.monthlyIncome()).isEqualByComparingTo("95000.00");
        assertThat(response.creditScore()).isEqualTo(790);
    }

    @Test
    @DisplayName("createUser: throws DuplicateEmailException when email is already registered")
    void createUser_throwsDuplicateEmailException_whenEmailExists() {
        CreateUserRequest request = new CreateUserRequest(
                "Alice",
                "ALICE@example.com",
                new BigDecimal("75000.00"),
                740
        );

        when(userRepository.existsByEmail("alice@example.com")).thenReturn(true);

        assertThatThrownBy(() -> userService.createUser(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("alice@example.com");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("getUserById: returns UserResponse when user exists")
    void getUserById_returnsUserResponse_whenFound() {
        User existing = new User("Bob", "bob@example.com", new BigDecimal("60000.00"), 710);
        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));

        UserResponse response = userService.getUserById(1L);

        assertThat(response.name()).isEqualTo("Bob");
        assertThat(response.email()).isEqualTo("bob@example.com");
        assertThat(response.monthlyIncome()).isEqualByComparingTo("60000.00");
        assertThat(response.creditScore()).isEqualTo(710);
    }

    @Test
    @DisplayName("getUserById: throws UserNotFoundException when user does not exist")
    void getUserById_throwsUserNotFoundException_whenMissing() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("updateUser: updates fields when email is not taken by another user")
    void updateUser_updatesFields_whenValid() {
        User existing = new User("Old Name", "old@example.com", new BigDecimal("50000.00"), 680);
        UpdateUserRequest updateUserRequest = new UpdateUserRequest(
                "New Name",
                "new@example.com",
                new BigDecimal("80000.00"),
                760
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(userRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserResponse updated = userService.updateUser(1L, updateUserRequest);

        assertThat(updated.name()).isEqualTo("New Name");
        assertThat(updated.email()).isEqualTo("new@example.com");
        assertThat(updated.monthlyIncome()).isEqualByComparingTo("80000.00");
        assertThat(updated.creditScore()).isEqualTo(760);
    }

    @Test
    @DisplayName("updateUser: throws DuplicateEmailException when email belongs to another user")
    void updateUser_throwsDuplicateEmailException_whenEmailTakenByAnotherUser() {
        User existingUser = new User("Alice", "alice@example.com", new BigDecimal("50000.00"), 680);
        User anotherUser = new User("Bob", "bob@example.com", new BigDecimal("70000.00"), 750);
        ReflectionTestUtils.setField(anotherUser, "id", 2L);

        UpdateUserRequest updateUserRequest = new UpdateUserRequest(
                "Alice Updated",
                "BOB@example.com",
                new BigDecimal("80000.00"),
                760
        );

        when(userRepository.findById(1L)).thenReturn(Optional.of(existingUser));
        when(userRepository.findByEmail("bob@example.com")).thenReturn(Optional.of(anotherUser));

        assertThatThrownBy(() -> userService.updateUser(1L, updateUserRequest))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("bob@example.com");

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("deleteUser: throws UserNotFoundException when id does not exist")
    void deleteUser_throwsUserNotFoundException_whenMissing() {
        when(userRepository.existsById(404L)).thenReturn(false);

        assertThatThrownBy(() -> userService.deleteUser(404L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("404");

        verify(userRepository, never()).deleteById(any());
    }
}
