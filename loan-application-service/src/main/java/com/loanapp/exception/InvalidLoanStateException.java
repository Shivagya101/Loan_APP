package com.loanapp.exception;

import com.loanapp.entity.LoanStatus;

public class InvalidLoanStateException extends RuntimeException {

    public InvalidLoanStateException(Long loanId, LoanStatus currentStatus) {
        super("Loan application " + loanId + " cannot be reviewed because its status is already " + currentStatus);
    }
}
