package com.loanapp.controller;

import com.loanapp.client.UserClientResponse;
import com.loanapp.client.UserServiceClient;
import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;
import com.loanapp.exception.DownstreamServiceException;
import com.loanapp.repository.LoanApplicationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class LoanApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LoanApplicationRepository loanApplicationRepository;

    @MockitoBean
    private UserServiceClient userServiceClient;

    private UserClientResponse stubRemoteUser(Long userId, String name, String email, String monthlyIncome, int creditScore) {
        UserClientResponse remoteUser = new UserClientResponse(
                userId,
                name,
                email,
                new BigDecimal(monthlyIncome),
                creditScore,
                LocalDateTime.now()
        );
        when(userServiceClient.getUserById(userId)).thenReturn(remoteUser);
        return remoteUser;
    }

    @Test
    @DisplayName("POST /api/loans creates an auto-approved loan and returns 201 Created")
    void applyForLoan_returns201_whenAutoApproved() throws Exception {
        UserClientResponse user = stubRemoteUser(101L, "Neha Gupta", "neha.loan@example.com", "100000.00", 790);

        String applyJson = """
                {
                  "userId": %d,
                  "requestedAmount": 240000.00,
                  "tenureMonths": 12,
                  "purpose": "Home Renovation"
                }
                """.formatted(user.id());

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(user.id()))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason", containsString("Auto-approved")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/loans/{loanId} returns 200 OK with persisted loan details")
    void getLoanById_returns200_whenFound() throws Exception {
        LoanApplication savedLoan = loanApplicationRepository.save(new LoanApplication(
                101L,
                new BigDecimal("240000.00"),
                12,
                "Home Renovation",
                LoanStatus.APPROVED,
                "Auto-approved"
        ));

        mockMvc.perform(get("/api/loans/{loanId}", savedLoan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedLoan.getId()))
                .andExpect(jsonPath("$.userId").value(101L))
                .andExpect(jsonPath("$.purpose").value("Home Renovation"))
                .andExpect(jsonPath("$.status").value("APPROVED"));
    }

    @Test
    @DisplayName("GET /api/loans returns 200 OK with paginated loan applications")
    void getLoans_returns200_withPaginatedLoans() throws Exception {
        loanApplicationRepository.save(new LoanApplication(
                105L, new BigDecimal("300000.00"), 24, "Car", LoanStatus.APPROVED, "Auto-approved"));

        mockMvc.perform(get("/api/loans")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].purpose").value("Car"))
                .andExpect(jsonPath("$.content[0].status").value("APPROVED"));
    }

    @Test
    @DisplayName("GET /api/loans/user/{userId} validates remote user and returns 200 OK with user loans")
    void getLoansByUserId_returns200_withUserLoans() throws Exception {
        UserClientResponse user = stubRemoteUser(106L, "Meera Joshi", "meera.loan@example.com", "200000.00", 800);
        loanApplicationRepository.save(new LoanApplication(
                user.id(), new BigDecimal("50000.00"), 12, "Gadget", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                user.id(), new BigDecimal("300000.00"), 24, "Car", LoanStatus.APPROVED, "Auto-approved"));

        mockMvc.perform(get("/api/loans/user/{userId}", user.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));
    }

    @Test
    @DisplayName("PATCH /api/loans/{loanId}/decision approves a PENDING_REVIEW loan and returns 200 OK")
    void reviewLoan_returns200_whenPendingReview() throws Exception {
        LoanApplication pendingLoan = loanApplicationRepository.save(new LoanApplication(
                102L,
                new BigDecimal("180000.00"),
                12,
                "Education",
                LoanStatus.PENDING_REVIEW,
                "Eligible for manual review"
        ));

        String approveJson = """
                {
                  "approved": true,
                  "reason": "Verified salary slips and employment history"
                }
                """;

        mockMvc.perform(patch("/api/loans/{loanId}/decision", pendingLoan.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(approveJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason").value("Verified salary slips and employment history"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps validation errors to 400 Bad Request with fieldErrors")
    void globalExceptionHandler_returns400_whenValidationFails() throws Exception {
        String invalidJson = """
                {
                  "userId": -5,
                  "requestedAmount": 100.00,
                  "tenureMonths": 1,
                  "purpose": ""
                }
                """;

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fieldErrors.userId").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.requestedAmount").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.tenureMonths").isNotEmpty())
                .andExpect(jsonPath("$.fieldErrors.purpose").isNotEmpty());
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps malformed JSON to 400 Bad Request")
    void globalExceptionHandler_returns400_whenJsonIsMalformed() throws Exception {
        String malformedJson = "{ \"userId\": 1, \"requestedAmount\": \"not-a-number\" ";

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(malformedJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorType").value("Bad Request"))
                .andExpect(jsonPath("$.errorMessage").value("Malformed JSON request or invalid parameter value"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps LoanNotFoundException to 404 Not Found")
    void globalExceptionHandler_returns404_whenLoanNotFound() throws Exception {
        mockMvc.perform(get("/api/loans/{loanId}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorType").value("Not Found"))
                .andExpect(jsonPath("$.errorMessage").value("No loan application exists with id: 999999"));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps InvalidLoanStateException to 409 Conflict")
    void globalExceptionHandler_returns409_whenLoanAlreadyFinalized() throws Exception {
        LoanApplication approvedLoan = loanApplicationRepository.save(new LoanApplication(
                107L,
                new BigDecimal("180000.00"),
                12,
                "Education",
                LoanStatus.APPROVED,
                "Auto-approved"
        ));

        String reviewJson = """
                {
                  "approved": false,
                  "reason": "Attempting to modify an already approved loan"
                }
                """;

        mockMvc.perform(patch("/api/loans/{loanId}/decision", approvedLoan.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(reviewJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.errorType").value("Conflict"))
                .andExpect(jsonPath("$.errorMessage", containsString("APPROVED")));
    }

    @Test
    @DisplayName("GlobalExceptionHandler: maps DownstreamServiceException to 503 Service Unavailable")
    void globalExceptionHandler_returns503_whenUserServiceFails() throws Exception {
        when(userServiceClient.getUserById(500L))
                .thenThrow(new DownstreamServiceException("user-service timed out"));

        String applyJson = """
                {
                  "userId": 500,
                  "requestedAmount": 50000.00,
                  "tenureMonths": 12,
                  "purpose": "Travel"
                }
                """;

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyJson))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.errorType").value("Service Unavailable"))
                .andExpect(jsonPath("$.errorMessage", containsString("user-service is currently unavailable")));
    }
}
