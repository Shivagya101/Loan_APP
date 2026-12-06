package com.loanapp.client;

import com.loanapp.dto.ApiErrorResponse;
import com.loanapp.exception.DownstreamServiceException;
import com.loanapp.exception.UserNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

public class UserServiceErrorDecoder implements ErrorDecoder {

    private static final Logger log = LoggerFactory.getLogger(UserServiceErrorDecoder.class);
    private static final String DEFAULT_NOT_FOUND_MESSAGE =
            "User not found (user-service returned HTTP 404 with no error details)";

    private final ErrorDecoder defaultDecoder = new Default();
    private final ObjectMapper objectMapper;

    public UserServiceErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();

        if (status == 404) {
            return new UserNotFoundException(extractErrorMessage(response));
        }

        if (status >= 500) {
            return new DownstreamServiceException(
                    "user-service returned an internal error (HTTP " + status + ")");
        }

        return defaultDecoder.decode(methodKey, response);
    }

    private String extractErrorMessage(Response response) {
        if (response.body() == null) {
            log.warn("user-service returned HTTP 404 with an empty response body");
            return DEFAULT_NOT_FOUND_MESSAGE;
        }
        try (InputStream bodyStream = response.body().asInputStream()) {
            ApiErrorResponse errorResponse = objectMapper.readValue(bodyStream, ApiErrorResponse.class);
            if (errorResponse != null && errorResponse.message() != null && !errorResponse.message().isBlank()) {
                return errorResponse.message();
            }
        } catch (Exception ex) {
            log.warn("Could not parse 404 error body from user-service: {}", ex.getMessage());
        }
        return DEFAULT_NOT_FOUND_MESSAGE;
    }
}
