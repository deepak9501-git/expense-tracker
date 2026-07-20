package com.expensetracker.dto;

import com.expensetracker.entity.MonthlyReport;

import java.math.BigDecimal;
import java.time.Instant;

public class MonthlyReportResponse {

    private Long id;
    private int year;
    private int month;
    private BigDecimal totalAmount;
    private String summaryJson;
    private Instant generatedAt;

    public static MonthlyReportResponse from(MonthlyReport report) {
        MonthlyReportResponse r = new MonthlyReportResponse();
        r.id = report.getId();
        r.year = report.getYear();
        r.month = report.getMonth();
        r.totalAmount = report.getTotalAmount();
        r.summaryJson = report.getSummaryJson();
        r.generatedAt = report.getGeneratedAt();
        return r;
    }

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

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getSummaryJson() {
        return summaryJson;
    }

    public void setSummaryJson(String summaryJson) {
        this.summaryJson = summaryJson;
    }

    public Instant getGeneratedAt() {
        return generatedAt;
    }

    public void setGeneratedAt(Instant generatedAt) {
        this.generatedAt = generatedAt;
    }
}
