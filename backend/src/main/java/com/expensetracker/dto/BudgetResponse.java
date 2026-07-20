package com.expensetracker.dto;

import com.expensetracker.entity.Budget;

import java.math.BigDecimal;

public class BudgetResponse {

    private Long id;
    private int year;
    private int month;
    private Long categoryId;
    private String categoryName;
    private BigDecimal limitAmount;
    private BigDecimal spentAmount;
    private boolean exceeded;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public void setLimitAmount(BigDecimal limitAmount) {
        this.limitAmount = limitAmount;
    }

    public BigDecimal getSpentAmount() {
        return spentAmount;
    }

    public void setSpentAmount(BigDecimal spentAmount) {
        this.spentAmount = spentAmount;
    }

    public boolean isExceeded() {
        return exceeded;
    }

    public void setExceeded(boolean exceeded) {
        this.exceeded = exceeded;
    }

    public static BudgetResponse from(Budget b, String categoryName, BigDecimal spent) {
        BudgetResponse r = new BudgetResponse();
        r.id = b.getId();
        r.year = b.getYear();
        r.month = b.getMonth();
        r.categoryId = b.getCategoryId();
        r.categoryName = categoryName;
        r.limitAmount = b.getLimitAmount();
        r.spentAmount = spent;
        r.exceeded = spent.compareTo(b.getLimitAmount()) > 0;
        return r;
    }
}
