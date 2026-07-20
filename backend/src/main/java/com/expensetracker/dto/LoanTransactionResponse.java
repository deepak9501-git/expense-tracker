package com.expensetracker.dto;

import com.expensetracker.entity.LoanTransaction;
import com.expensetracker.entity.LoanTransactionType;

import java.math.BigDecimal;
import java.time.Instant;

public class LoanTransactionResponse {

    private Long id;
    private BigDecimal amount;
    private LoanTransactionType type;
    private String description;
    private Instant createdAt;

    public static LoanTransactionResponse from(LoanTransaction t) {
        LoanTransactionResponse r = new LoanTransactionResponse();
        r.id = t.getId();
        r.amount = t.getAmount();
        r.type = t.getType();
        r.description = t.getDescription();
        r.createdAt = t.getCreatedAt();
        return r;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LoanTransactionType getType() {
        return type;
    }

    public void setType(LoanTransactionType type) {
        this.type = type;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
