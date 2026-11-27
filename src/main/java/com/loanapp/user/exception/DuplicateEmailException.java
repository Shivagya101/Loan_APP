package com.loanapp.user.exception;

import com.loanapp.common.exception.BusinessConflictException;

public class DuplicateEmailException extends BusinessConflictException {

    public DuplicateEmailException(String email) {
        super("Email is already registered: " + email);
    }
}
