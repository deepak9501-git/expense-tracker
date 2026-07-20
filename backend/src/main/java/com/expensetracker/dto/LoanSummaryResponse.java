package com.expensetracker.dto;

import com.expensetracker.entity.User;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class LoanSummaryResponse {

    private BigDecimal creditLimit;
    private BigDecimal outstanding;
    private BigDecimal available;
    private boolean eligible;
    private List<LoanTransactionResponse> transactions = new ArrayList<>();

    public static LoanSummaryResponse from(User user, List<LoanTransactionResponse> transactions) {
        LoanSummaryResponse r = new LoanSummaryResponse();
        r.creditLimit = user.getLoanCreditLimit();
        r.outstanding = user.getLoanOutstanding();
        r.available = user.getLoanCreditLimit().subtract(user.getLoanOutstanding()).max(BigDecimal.ZERO);
        r.eligible = r.available.compareTo(BigDecimal.ZERO) > 0;
        r.transactions = transactions;
        return r;
    }

    public BigDecimal getCreditLimit() {
        return creditLimit;
    }

    public void setCreditLimit(BigDecimal creditLimit) {
        this.creditLimit = creditLimit;
    }

    public BigDecimal getOutstanding() {
        return outstanding;
    }

    public void setOutstanding(BigDecimal outstanding) {
        this.outstanding = outstanding;
    }

    public BigDecimal getAvailable() {
        return available;
    }

    public void setAvailable(BigDecimal available) {
        this.available = available;
    }

    public boolean isEligible() {
        return eligible;
    }

    public void setEligible(boolean eligible) {
        this.eligible = eligible;
    }

    public List<LoanTransactionResponse> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<LoanTransactionResponse> transactions) {
        this.transactions = transactions;
    }
}
