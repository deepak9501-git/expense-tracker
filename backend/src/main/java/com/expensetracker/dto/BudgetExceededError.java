package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.List;

public class BudgetExceededError extends ApiError {

    private String code = "BUDGET_EXCEEDED";
    private String scenario;
    private List<String> warnings;
    private BigDecimal overageAmount;
    private BigDecimal loanCreditLimit;
    private BigDecimal loanOutstanding;
    private BigDecimal loanAvailable;
    private boolean loanLimitSet;

    public BudgetExceededError(BudgetExceedAnalysis analysis) {
        super(409, buildMessage(analysis));
        this.scenario = analysis.getScenario();
        this.warnings = analysis.getWarnings();
        this.overageAmount = analysis.getOverageAmount();
        this.loanCreditLimit = analysis.getLoanCreditLimit();
        this.loanOutstanding = analysis.getLoanOutstanding();
        this.loanAvailable = analysis.getLoanAvailable();
        this.loanLimitSet = analysis.isLoanLimitSet();
        if (BudgetExceedAnalysis.LOAN_LIMIT_REQUIRED.equals(scenario)) {
            this.code = "LOAN_LIMIT_REQUIRED";
        } else if (BudgetExceedAnalysis.LOAN_INSUFFICIENT.equals(scenario)) {
            this.code = "LOAN_INSUFFICIENT";
        }
    }

    private static String buildMessage(BudgetExceedAnalysis a) {
        if (BudgetExceedAnalysis.LOAN_LIMIT_REQUIRED.equals(a.getScenario())) {
            return "Set your loan credit limit before spending over budget.";
        }
        if (BudgetExceedAnalysis.LOAN_INSUFFICIENT.equals(a.getScenario())) {
            return "Expense overage exceeds your available loan. Cannot add this expense.";
        }
        return "This expense exceeds your budget. The overage can be covered from your loan.";
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getScenario() {
        return scenario;
    }

    public void setScenario(String scenario) {
        this.scenario = scenario;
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
}
