package com.loanapp.loan.exception;

import com.loanapp.common.exception.BusinessConflictException;
import com.loanapp.loan.entity.LoanStatus;

public class InvalidLoanStateException extends BusinessConflictException {

    public InvalidLoanStateException(Long loanId, LoanStatus currentStatus) {
        super("Loan application " + loanId + " cannot be reviewed because its status is already " + currentStatus);
    }
}
