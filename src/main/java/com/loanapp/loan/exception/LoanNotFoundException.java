package com.loanapp.loan.exception;

import com.loanapp.common.exception.ResourceNotFoundException;

public class LoanNotFoundException extends ResourceNotFoundException {

    public LoanNotFoundException(Long loanId) {
        super("No loan application exists with id: " + loanId);
    }
}
