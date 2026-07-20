package com.expensetracker.dto;

import com.expensetracker.entity.Expense;
import com.expensetracker.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public class ExpenseResponse {

    private Long id;
    private Long categoryId;
    private String categoryName;
    private BigDecimal amount;
    private LocalDate expenseDate;
    private String description;
    private PaymentMethod paymentMethod;
    /** Amount auto-borrowed on loan when expense exceeded budget */
    private BigDecimal loanBorrowed;

    public static ExpenseResponse from(Expense e, String categoryName) {
        ExpenseResponse r = new ExpenseResponse();
        r.id = e.getId();
        r.categoryId = e.getCategoryId();
        r.categoryName = categoryName;
        r.amount = e.getAmount();
        r.expenseDate = e.getExpenseDate();
        r.description = e.getDescription();
        r.paymentMethod = e.getPaymentMethod();
        r.loanBorrowed = e.getLoanBorrowedAmount();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public void setExpenseDate(LocalDate expenseDate) {
        this.expenseDate = expenseDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PaymentMethod getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(PaymentMethod paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public BigDecimal getLoanBorrowed() {
        return loanBorrowed;
    }

    public void setLoanBorrowed(BigDecimal loanBorrowed) {
        this.loanBorrowed = loanBorrowed;
    }
}
