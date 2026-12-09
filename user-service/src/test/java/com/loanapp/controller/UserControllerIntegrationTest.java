package com.loanapp.controller;

import com.loanapp.entity.User;
import com.loanapp.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("POST /api/users creates a new user and returns 201 Created")
    void createUser_returns201_whenValid() throws Exception {
        String requestJson = """
                {
                  "name": "Priya Verma",
                  "email": "priya.integration@example.com",
                  "monthlyIncome": 120000.00,
                  "creditScore": 810
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.name").value("Priya Verma"))
                .andExpect(jsonPath("$.email").value("priya.integration@example.com"))
                .andExpect(jsonPath("$.monthlyIncome").value(120000.0))
                .andExpect(jsonPath("$.creditScore").value(810))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/users/{userId} returns 200 OK with persisted user details")
    void getUserById_returns200_whenFound() throws Exception {
        User saved = userRepository.save(new User(
                "Priya Verma",
                "priya.get@example.com",
                new BigDecimal("120000.00"),
                810
        ));

        mockMvc.perform(get("/api/users/{userId}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.name").value("Priya Verma"))
                .andExpect(jsonPath("$.email").value("priya.get@example.com"))
                .andExpect(jsonPath("$.monthlyIncome").value(120000.0))
                .andExpect(jsonPath("$.creditScore").value(810))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/users returns 200 OK with registered users")
    void getAllUsers_returns200_withRegisteredUsers() throws Exception {
        userRepository.save(new User(
                "Ananya Rao",
                "ananya.list@example.com",
                new BigDecimal("110000.00"),
                785
        ));

        mockMvc.perform(get("/api/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].email").value("ananya.list@example.com"));
    }

    @Test
    @DisplayName("PUT /api/users/{userId} updates an existing user and returns 200 OK")
    void updateUser_returns200_withUpdatedFields() throws Exception {
        User saved = userRepository.save(new User(
                "Rahul",
                "rahul.integration@example.com",
                new BigDecimal("60000.00"),
                700
        ));

        String updateJson = """
                {
                  "name": "Rahul Mehta",
                  "email": "rahul.integration@example.com",
                  "monthlyIncome": 95000.00,
                  "creditScore": 775
                }
                """;

        mockMvc.perform(put("/api/users/{userId}", saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.name").value("Rahul Mehta"))
                .andExpect(jsonPath("$.email").value("rahul.integration@example.com"))
                .andExpect(jsonPath("$.monthlyIncome").value(95000.0))
                .andExpect(jsonPath("$.creditScore").value(775))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("DELETE /api/users/{userId} returns 204 No Content and removes user")
    void deleteUser_returns204_andDeletesRow() throws Exception {
        User saved = userRepository.save(new User(
                "To Delete",
                "delete.integration@example.com",
                new BigDecimal("50000.00"),
                690
        ));

        mockMvc.perform(delete("/api/users/{userId}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(userRepository.existsById(saved.getId())).isFalse();
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps validation errors to 400 Bad Request with fieldErrors")
    void globalExceptionHandler_returns400_whenValidationFails() throws Exception {
        String invalidJson = """
                {
                  "name": "",
                  "email": "not-an-email",
                  "monthlyIncome": -100,
                  "creditScore": 150
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.name").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.email").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.monthlyIncome").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.creditScore").isNotEmpty());
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps malformed JSON to 400 Bad Request")
    void globalExceptionHandler_returns400_whenJsonIsMalformed() throws Exception {
        String malformedJson = "{ \"name\": \"Broken JSON\" ";

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformedJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorType").value("Bad Request"))
                .andExpect(jsonPath("$.errorMessage").value("Malformed JSON request or invalid parameter value"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps UserNotFoundException to 404 Not Found")
    void globalExceptionHandler_returns404_whenUserNotFound() throws Exception {
        mockMvc.perform(get("/api/users/{userId}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorType").value("Not Found"))
                .andExpect(jsonPath("$.errorMessage").value("No user exists with id: 999999"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps DuplicateEmailException to 409 Conflict")
    void globalExceptionHandler_returns409_whenDuplicateEmail() throws Exception {
        userRepository.save(new User(
                "Existing User",
                "dup.integration@example.com",
                new BigDecimal("70000.00"),
                730
        ));

        String duplicateJson = """
                {
                  "name": "Another User",
                  "email": "DUP.INTEGRATION@example.com",
                  "monthlyIncome": 90000.00,
                  "creditScore": 750
                }
                """;

        mockMvc.perform(post("/api/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errorType").value("Conflict"))
                .andExpect(jsonPath("$.errorMessage").value("Email is already registered: dup.integration@example.com"));
    }
}
