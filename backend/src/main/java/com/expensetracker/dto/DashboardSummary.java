package com.expensetracker.dto;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class DashboardSummary {

    private int year;
    private int month;
    private BigDecimal totalSpent = BigDecimal.ZERO;
    private BigDecimal overallBudgetLimit;
    private boolean budgetExceeded;
    private long unreadNotifications;
    private BigDecimal loanOutstanding = BigDecimal.ZERO;
    private BigDecimal loanCreditLimit = BigDecimal.ZERO;
    private BigDecimal loanAvailable = BigDecimal.ZERO;
    private List<CategorySpend> byCategory = new ArrayList<>();

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getMonth() {
        return month;
    }

    public void setMonth(int month) {
        this.month = month;
    }

    public BigDecimal getTotalSpent() {
        return totalSpent;
    }

    public void setTotalSpent(BigDecimal totalSpent) {
        this.totalSpent = totalSpent;
    }

    public BigDecimal getOverallBudgetLimit() {
        return overallBudgetLimit;
    }

    public void setOverallBudgetLimit(BigDecimal overallBudgetLimit) {
        this.overallBudgetLimit = overallBudgetLimit;
    }

    public boolean isBudgetExceeded() {
        return budgetExceeded;
    }

    public void setBudgetExceeded(boolean budgetExceeded) {
        this.budgetExceeded = budgetExceeded;
    }

    public long getUnreadNotifications() {
        return unreadNotifications;
    }

    public void setUnreadNotifications(long unreadNotifications) {
        this.unreadNotifications = unreadNotifications;
    }

    public BigDecimal getLoanOutstanding() {
        return loanOutstanding;
    }

    public void setLoanOutstanding(BigDecimal loanOutstanding) {
        this.loanOutstanding = loanOutstanding;
    }

    public BigDecimal getLoanCreditLimit() {
        return loanCreditLimit;
    }

    public void setLoanCreditLimit(BigDecimal loanCreditLimit) {
        this.loanCreditLimit = loanCreditLimit;
    }

    public BigDecimal getLoanAvailable() {
        return loanAvailable;
    }

    public void setLoanAvailable(BigDecimal loanAvailable) {
        this.loanAvailable = loanAvailable;
    }

    public List<CategorySpend> getByCategory() {
        return byCategory;
    }

    public void setByCategory(List<CategorySpend> byCategory) {
        this.byCategory = byCategory;
    }

    public static class CategorySpend {
        private Long categoryId;
        private String categoryName;
        private BigDecimal amount;

        public CategorySpend() {
        }

        public CategorySpend(Long categoryId, String categoryName, BigDecimal amount) {
            this.categoryId = categoryId;
            this.categoryName = categoryName;
            this.amount = amount;
        }

        public Long getCategoryId() {
            return categoryId;
        }

        public void setCategoryId(Long categoryId) {
            this.categoryId = categoryId;
        }

        public String getCategoryName() {
            return categoryName;
        }

        public void setCategoryName(String categoryName) {
            this.categoryName = categoryName;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public void setAmount(BigDecimal amount) {
            this.amount = amount;
        }
    }
}
