package com.expensetracker.controller;

import com.expensetracker.dto.LoanActionRequest;
import com.expensetracker.dto.LoanLimitRequest;
import com.expensetracker.dto.LoanSummaryResponse;
import com.expensetracker.security.SecurityUtils;
import com.expensetracker.service.LoanService;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping
    public LoanSummaryResponse summary() {
        return loanService.getSummary(SecurityUtils.currentUserId());
    }

    @PutMapping("/limit")
    public LoanSummaryResponse setLimit(@Valid @RequestBody LoanLimitRequest request) {
        return loanService.setCreditLimit(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/borrow")
    public LoanSummaryResponse borrow(@Valid @RequestBody LoanActionRequest request) {
        return loanService.borrow(SecurityUtils.currentUserId(), request);
    }

    @PostMapping("/repay")
    public LoanSummaryResponse repay(@Valid @RequestBody LoanActionRequest request) {
        return loanService.repay(SecurityUtils.currentUserId(), request);
    }
}
