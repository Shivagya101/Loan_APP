package com.loanapp.user.controller;

import com.loanapp.user.entity.User;
import com.loanapp.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("POST /api/users creates user (201) and GET /api/users/{id} returns it (200)")
    void createAndGetUser_endToEnd() throws Exception {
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

        User saved = userRepository.findByEmail("priya.integration@example.com").orElseThrow();

        mockMvc.perform(get("/api/users/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.name").value("Priya Verma"))
                .andExpect(jsonPath("$.email").value("priya.integration@example.com"))
                .andExpect(jsonPath("$.monthlyIncome").value(120000.0))
                .andExpect(jsonPath("$.creditScore").value(810))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/users returns 409 Conflict when email is already taken")
    void createUser_returns409_whenDuplicateEmail() throws Exception {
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
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Email is already registered: dup.integration@example.com"));
    }

    @Test
    @DisplayName("POST /api/users returns 400 Bad Request with field errors for invalid payload")
    void createUser_returns400_whenValidationFails() throws Exception {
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
    @DisplayName("GET /api/users/{id} returns 404 Not Found when user does not exist")
    void getUserById_returns404_whenMissing() throws Exception {
        mockMvc.perform(get("/api/users/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("No user exists with id: 999999"));
    }

    @Test
    @DisplayName("PUT /api/users/{id} updates an existing user and returns 200 OK")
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

        mockMvc.perform(put("/api/users/{id}", saved.getId())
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
    @DisplayName("DELETE /api/users/{id} returns 204 No Content and removes user")
    void deleteUser_returns204_andDeletesRow() throws Exception {
        User saved = userRepository.save(new User(
                "To Delete",
                "delete.integration@example.com",
                new BigDecimal("50000.00"),
                690
        ));

        mockMvc.perform(delete("/api/users/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/{id}", saved.getId()))
                .andExpect(status().isNotFound());
    }
}
