package com.loanapp.client;

import com.loanapp.dto.ApiErrorResponse;
import com.loanapp.exception.DownstreamServiceException;
import com.loanapp.exception.UserNotFoundException;
import feign.Response;
import feign.codec.ErrorDecoder;
import tools.jackson.databind.ObjectMapper;

import java.io.InputStream;

public class UserServiceErrorDecoder implements ErrorDecoder {

    private final ErrorDecoder defaultDecoder = new Default();
    private final ObjectMapper objectMapper;

    public UserServiceErrorDecoder(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public Exception decode(String methodKey, Response response) {
        int status = response.status();

        if (status == 404) {
            return new UserNotFoundException(readErrorMessage(response));
        }

        if (status >= 500) {
            return new DownstreamServiceException(
                    "user-service returned an internal error (HTTP " + status + ")");
        }

        return defaultDecoder.decode(methodKey, response);
    }

    private String readErrorMessage(Response response) {
        try (InputStream bodyStream = response.body().asInputStream()) {
            ApiErrorResponse errorResponse = objectMapper.readValue(bodyStream, ApiErrorResponse.class);
            return errorResponse.errorMessage();
        } catch (Exception exception) {
            return "Requested user was not found in user-service";
        }
    }
}
