package com.expensetracker.exception;

import com.expensetracker.dto.BudgetExceedAnalysis;

public class BudgetExceededException extends RuntimeException {

    private final BudgetExceedAnalysis analysis;

    public BudgetExceededException(BudgetExceedAnalysis analysis) {
        super("Budget will be exceeded");
        this.analysis = analysis;
    }

    public BudgetExceedAnalysis getAnalysis() {
        return analysis;
    }
}
