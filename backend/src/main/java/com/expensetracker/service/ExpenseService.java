package com.expensetracker.service;

import com.expensetracker.dto.BudgetExceedAnalysis;
import com.expensetracker.dto.ExpenseRequest;
import com.expensetracker.dto.ExpenseResponse;
import com.expensetracker.entity.Expense;
import com.expensetracker.exception.BadRequestException;
import com.expensetracker.exception.BudgetExceededException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.ExpenseRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Service
public class ExpenseService {

    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;
    private final BudgetService budgetService;
    private final LoanService loanService;

    public ExpenseService(ExpenseRepository expenseRepository,
                          CategoryService categoryService,
                          BudgetService budgetService,
                          LoanService loanService) {
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
        this.budgetService = budgetService;
        this.loanService = loanService;
    }

    public Page<ExpenseResponse> search(Long userId, LocalDate from, LocalDate to, Long categoryId, Pageable pageable) {
        return expenseRepository.search(userId, from, to, categoryId, pageable)
                .map(e -> ExpenseResponse.from(e, categoryService.getCategoryName(e.getCategoryId())));
    }

    @Transactional
    public ExpenseResponse create(Long userId, ExpenseRequest request) {
        categoryService.validateCategoryForUser(userId, request.getCategoryId());
        BigDecimal loanBorrowed = handleBudgetAndLoan(userId, request, null);
        Expense expense = saveExpense(userId, request, loanBorrowed);
        budgetService.checkBudgetsAfterExpense(userId, expense.getExpenseDate(),
                expense.getCategoryId(), expense.getAmount());
        ExpenseResponse response = ExpenseResponse.from(expense, categoryService.getCategoryName(expense.getCategoryId()));
        response.setLoanBorrowed(loanBorrowed);
        return response;
    }

    @Transactional
    public ExpenseResponse update(Long userId, Long id, ExpenseRequest request) {
        Expense expense = getOwned(userId, id);
        reverseLinkedLoan(userId, expense);

        categoryService.validateCategoryForUser(userId, request.getCategoryId());
        BigDecimal loanBorrowed = handleBudgetAndLoan(userId, request, id);
        expense.setCategoryId(request.getCategoryId());
        expense.setAmount(request.getAmount());
        expense.setExpenseDate(request.getExpenseDate());
        expense.setDescription(request.getDescription());
        expense.setPaymentMethod(request.getPaymentMethod());
        expense.setLoanBorrowedAmount(loanBorrowed);
        expense = expenseRepository.save(expense);
        budgetService.checkBudgetsAfterExpense(userId, expense.getExpenseDate(),
                expense.getCategoryId(), expense.getAmount());
        ExpenseResponse response = ExpenseResponse.from(expense, categoryService.getCategoryName(expense.getCategoryId()));
        response.setLoanBorrowed(loanBorrowed);
        return response;
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Expense expense = getOwned(userId, id);
        reverseLinkedLoan(userId, expense);
        expenseRepository.delete(expense);
    }

    private void reverseLinkedLoan(Long userId, Expense expense) {
        BigDecimal linked = expense.getLoanBorrowedAmount();
        if (linked != null && linked.compareTo(BigDecimal.ZERO) > 0) {
            loanService.reverseAutoLoan(userId, linked,
                    "Reversal for expense on " + expense.getExpenseDate()
                            + (expense.getDescription() != null ? " (" + expense.getDescription() + ")" : ""));
        }
    }

    private BigDecimal handleBudgetAndLoan(Long userId, ExpenseRequest request, Long excludeExpenseId) {
        BudgetExceedAnalysis analysis = budgetService.analyzeExceed(
                userId, request.getExpenseDate(), request.getCategoryId(),
                request.getAmount(), excludeExpenseId);

        if (!analysis.isExceeded()) {
            return BigDecimal.ZERO;
        }

        if (!request.isConfirmExceed()) {
            throw new BudgetExceededException(analysis);
        }

        if (!analysis.isLoanLimitSet()) {
            throw new BadRequestException("Set your loan credit limit on the Loans page before over-budget expenses.");
        }
        if (BudgetExceedAnalysis.LOAN_INSUFFICIENT.equals(analysis.getScenario())) {
            throw new BadRequestException(String.format(
                    "Cannot add expense: overage %s exceeds available loan %s.",
                    analysis.getOverageAmount(), analysis.getLoanAvailable()));
        }

        BigDecimal overage = analysis.getOverageAmount();
        if (overage.compareTo(BigDecimal.ZERO) > 0) {
            String desc = "Auto-loan for over-budget expense on " + request.getExpenseDate();
            loanService.borrowForBudgetOverage(userId, overage, desc);
            return overage;
        }
        return BigDecimal.ZERO;
    }

    private Expense saveExpense(Long userId, ExpenseRequest request, BigDecimal loanBorrowed) {
        Expense expense = new Expense();
        expense.setUserId(userId);
        expense.setCategoryId(request.getCategoryId());
        expense.setAmount(request.getAmount());
        expense.setExpenseDate(request.getExpenseDate());
        expense.setDescription(request.getDescription());
        expense.setPaymentMethod(request.getPaymentMethod());
        expense.setLoanBorrowedAmount(loanBorrowed);
        return expenseRepository.save(expense);
    }

    private Expense getOwned(Long userId, Long id) {
        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Expense not found"));
        if (!expense.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Expense not found");
        }
        return expense;
    }
}
