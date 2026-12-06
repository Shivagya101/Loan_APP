package com.loanapp.controller;

import com.loanapp.client.UserClientResponse;
import com.loanapp.client.UserServiceClient;
import com.loanapp.entity.LoanApplication;
import com.loanapp.entity.LoanStatus;
import com.loanapp.exception.DownstreamServiceException;
import com.loanapp.exception.UserNotFoundException;
import com.loanapp.repository.LoanApplicationRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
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
    @DisplayName("POST /api/loans auto-approves high-score user (201) and GET /api/loans/{id} returns all fields (200)")
    void applyAndGetLoan_autoApproved_endToEnd() throws Exception {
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
                .andExpect(jsonPath("$.requestedAmount").value(240000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Home Renovation"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason", containsString("Auto-approved")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        LoanApplication savedLoan = loanApplicationRepository.findByUserId(user.id()).getFirst();

        mockMvc.perform(get("/api/loans/{id}", savedLoan.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedLoan.getId()))
                .andExpect(jsonPath("$.userId").value(user.id()))
                .andExpect(jsonPath("$.requestedAmount").value(240000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Home Renovation"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason", containsString("Auto-approved")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/loans sets PENDING_REVIEW for mid credit score, PATCH approves it, and repeat PATCH returns 409")
    void applyPendingLoan_manualApprove_andRejectSecondReview() throws Exception {
        UserClientResponse midUser = stubRemoteUser(102L, "Arjun Nair", "arjun.loan@example.com", "90000.00", 700);

        String applyJson = """
                {
                  "userId": %d,
                  "requestedAmount": 180000.00,
                  "tenureMonths": 12,
                  "purpose": "Education"
                }
                """.formatted(midUser.id());

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(applyJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(midUser.id()))
                .andExpect(jsonPath("$.requestedAmount").value(180000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Education"))
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.decisionReason", containsString("manual review")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        LoanApplication pendingLoan = loanApplicationRepository.findByUserId(midUser.id()).getFirst();

        String approveDecisionJson = """
                {
                  "approved": true,
                  "reason": "Verified salary slips and employment history"
                }
                """;

        mockMvc.perform(patch("/api/loans/{id}/decision", pendingLoan.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(approveDecisionJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pendingLoan.getId()))
                .andExpect(jsonPath("$.userId").value(midUser.id()))
                .andExpect(jsonPath("$.requestedAmount").value(180000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Education"))
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.decisionReason").value("Verified salary slips and employment history"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        mockMvc.perform(patch("/api/loans/{id}/decision", pendingLoan.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(approveDecisionJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message", containsString("APPROVED")));
    }

    @Test
    @DisplayName("PATCH /api/loans/{id}/decision rejects a PENDING_REVIEW loan when approved is false")
    void manualReject_pendingLoan() throws Exception {
        LoanApplication pending = loanApplicationRepository.save(new LoanApplication(
                103L,
                new BigDecimal("120000.00"),
                12,
                "Medical Emergency",
                LoanStatus.PENDING_REVIEW,
                "Eligible for manual review"
        ));

        String rejectJson = """
                {
                  "approved": false,
                  "reason": "High existing credit card utilization"
                }
                """;

        mockMvc.perform(patch("/api/loans/{id}/decision", pending.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rejectJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(pending.getId()))
                .andExpect(jsonPath("$.userId").value(103L))
                .andExpect(jsonPath("$.requestedAmount").value(120000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Medical Emergency"))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason").value("High existing credit card utilization"))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("POST /api/loans rejects application when existing approved exposure + new request exceed 24x income")
    void applyForLoan_rejects_whenExposureLimitExceeded() throws Exception {
        UserClientResponse user = stubRemoteUser(104L, "Vikram Singh", "vikram.loan@example.com", "50000.00", 810);

        loanApplicationRepository.save(new LoanApplication(
                user.id(),
                new BigDecimal("1100000.00"),
                60,
                "Existing Home Loan",
                LoanStatus.APPROVED,
                "Auto-approved"
        ));

        String secondLoanJson = """
                {
                  "userId": %d,
                  "requestedAmount": 150000.00,
                  "tenureMonths": 12,
                  "purpose": "Two Wheeler"
                }
                """.formatted(user.id());

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(secondLoanJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.userId").value(user.id()))
                .andExpect(jsonPath("$.requestedAmount").value(150000.0))
                .andExpect(jsonPath("$.tenureMonths").value(12))
                .andExpect(jsonPath("$.purpose").value("Two Wheeler"))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.decisionReason", containsString("Total loan exposure")))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    @DisplayName("GET /api/loans supports JPQL filtering + pagination, and GET /api/loans/user/{userId} lists user loans")
    void getLoans_filteringPaginationAndByUser() throws Exception {
        UserClientResponse user = stubRemoteUser(105L, "Meera Joshi", "meera.loan@example.com", "200000.00", 800);

        loanApplicationRepository.save(new LoanApplication(
                user.id(), new BigDecimal("50000.00"), 12, "Gadget", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                user.id(), new BigDecimal("300000.00"), 24, "Car", LoanStatus.APPROVED, "Auto-approved"));
        loanApplicationRepository.save(new LoanApplication(
                user.id(), new BigDecimal("400000.00"), 36, "Business", LoanStatus.REJECTED, "Rejected"));

        mockMvc.perform(get("/api/loans")
                        .param("status", "APPROVED")
                        .param("minAmount", "100000.00")
                        .param("page", "0")
                        .param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[?(@.userId == " + user.id() + ")]", hasSize(1)))
                .andExpect(jsonPath("$.content[?(@.userId == " + user.id() + ")].purpose").value("Car"));

        mockMvc.perform(get("/api/loans/user/{userId}", user.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));
    }

    @Test
    @DisplayName("Error handling: returns 400 for invalid DTO, 404 for missing remote userId, and 404 for missing loanId")
    void errorScenarios_validationAndNotFound() throws Exception {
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

        when(userServiceClient.getUserById(999999L))
                .thenThrow(new UserNotFoundException("No user exists with id: 999999"));

        String missingUserJson = """
                {
                  "userId": 999999,
                  "requestedAmount": 50000.00,
                  "tenureMonths": 12,
                  "purpose": "Travel"
                }
                """;

        mockMvc.perform(post("/api/loans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(missingUserJson))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No user exists with id: 999999"));

        mockMvc.perform(get("/api/loans/{id}", 999999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No loan application exists with id: 999999"));
    }

    @Test
    @DisplayName("POST /api/loans returns 503 Service Unavailable when downstream user-service fails")
    void applyForLoan_returns503_whenUserServiceUnavailable() throws Exception {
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
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message", containsString("user-service is currently unavailable")));
    }
}
