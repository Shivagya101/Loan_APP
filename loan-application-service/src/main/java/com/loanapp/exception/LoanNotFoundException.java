package com.loanapp.exception;

public class LoanNotFoundException extends RuntimeException {

    public LoanNotFoundException(Long loanId) {
        super("No loan application exists with id: " + loanId);
    }
}
