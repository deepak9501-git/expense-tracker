package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Result of checking whether an expense would exceed budget and how loans apply.
 */
public class BudgetExceedAnalysis {

    public static final String LOAN_LIMIT_REQUIRED = "LOAN_LIMIT_REQUIRED";
    public static final String LOAN_INSUFFICIENT = "LOAN_INSUFFICIENT";
    public static final String CONFIRM_WITH_LOAN = "CONFIRM_WITH_LOAN";

    private List<String> warnings = new ArrayList<>();
    private BigDecimal overageAmount = BigDecimal.ZERO;
    private BigDecimal loanCreditLimit = BigDecimal.ZERO;
    private BigDecimal loanOutstanding = BigDecimal.ZERO;
    private BigDecimal loanAvailable = BigDecimal.ZERO;
    private boolean loanLimitSet;
    private String scenario;

    public boolean isExceeded() {
        return warnings != null && !warnings.isEmpty();
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public BigDecimal getOverageAmount() {
        return overageAmount;
    }

    public void setOverageAmount(BigDecimal overageAmount) {
        this.overageAmount = overageAmount;
    }

    public BigDecimal getLoanCreditLimit() {
        return loanCreditLimit;
    }

    public void setLoanCreditLimit(BigDecimal loanCreditLimit) {
        this.loanCreditLimit = loanCreditLimit;
    }

    public BigDecimal getLoanOutstanding() {
        return loanOutstanding;
    }

    public void setLoanOutstanding(BigDecimal loanOutstanding) {
        this.loanOutstanding = loanOutstanding;
    }

    public BigDecimal getLoanAvailable() {
        return loanAvailable;
    }

    public void setLoanAvailable(BigDecimal loanAvailable) {
        this.loanAvailable = loanAvailable;
    }

    public boolean isLoanLimitSet() {
        return loanLimitSet;
    }

    public void setLoanLimitSet(boolean loanLimitSet) {
        this.loanLimitSet = loanLimitSet;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
    }
}
