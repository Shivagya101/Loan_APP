package com.loanapp.user.exception;

import com.loanapp.common.exception.ResourceNotFoundException;

public class UserNotFoundException extends ResourceNotFoundException {

    public UserNotFoundException(Long userId) {
        super("No user exists with id: " + userId);
    }
}
