package com.loanapp.exception;

public class UserNotFoundException extends RuntimeException {

    public UserNotFoundException(Long userId) {
        super("No user exists with id: " + userId);
    }
}
