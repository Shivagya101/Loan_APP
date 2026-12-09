package com.loanapp.client;

import com.loanapp.exception.DownstreamServiceException;
import com.loanapp.exception.UserNotFoundException;
import feign.Request;
import feign.Response;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;

class UserServiceErrorDecoderTest {

    private UserServiceErrorDecoder errorDecoder;

    @BeforeEach
    void setUp() {
        errorDecoder = new UserServiceErrorDecoder(JsonMapper.builder().build());
    }

    private Response buildErrorResponse(int status, String body) {
        Request dummyRequest = Request.create(
                Request.HttpMethod.GET,
                "http://localhost:8081/api/users/999",
                Collections.emptyMap(),
                null,
                StandardCharsets.UTF_8,
                null
        );
        return Response.builder()
                .status(status)
                .request(dummyRequest)
                .headers(Collections.emptyMap())
                .body(body, StandardCharsets.UTF_8)
                .build();
    }

    @Test
    @DisplayName("Maps HTTP 404 with ApiErrorResponse JSON to UserNotFoundException with exact downstream message")
    void mapsHttp404WithApiErrorJson_toUserNotFoundException() {
        String errorJson = """
                {
                  "timestamp": "2026-12-08T19:00:00",
                  "status": 404,
                  "errorType": "Not Found",
                  "errorMessage": "No user exists with id: 999",
                  "fieldErrors": {}
                }
                """;

        Exception translatedException = errorDecoder.decode(
                "UserServiceClient#getUserById(Long)", buildErrorResponse(404, errorJson));

        assertThat(translatedException)
                .isInstanceOf(UserNotFoundException.class)
                .hasMessage("No user exists with id: 999");
    }

    @Test
    @DisplayName("Maps HTTP 5xx response from user-service to DownstreamServiceException")
    void mapsHttp500Response_toDownstreamServiceException() {
        Exception translatedException = errorDecoder.decode(
                "UserServiceClient#getUserById(Long)", buildErrorResponse(500, "Internal Error"));

        assertThat(translatedException)
                .isInstanceOf(DownstreamServiceException.class)
                .hasMessageContaining("HTTP 500");
    }
}
