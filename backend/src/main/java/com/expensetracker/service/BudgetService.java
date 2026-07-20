package com.expensetracker.service;

import com.expensetracker.dto.BudgetRequest;
import com.expensetracker.dto.BudgetResponse;
import com.expensetracker.dto.BudgetExceedAnalysis;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.NotificationType;
import com.expensetracker.entity.User;
import com.expensetracker.exception.BadRequestException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.BudgetRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BudgetService {

    private final BudgetRepository budgetRepository;
    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;
    private final NotificationService notificationService;
    private final UserRepository userRepository;
    private final LoanService loanService;

    public BudgetService(BudgetRepository budgetRepository,
                         ExpenseRepository expenseRepository,
                         CategoryService categoryService,
                         NotificationService notificationService,
                         UserRepository userRepository,
                         LoanService loanService) {
        this.budgetRepository = budgetRepository;
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
        this.loanService = loanService;
    }

    public List<BudgetResponse> list(Long userId, int year, int month) {
        return budgetRepository.findByUserIdAndYearAndMonth(userId, year, month).stream()
                .map(b -> toResponse(userId, b))
                .collect(Collectors.toList());
    }

    @Transactional
    public BudgetResponse create(Long userId, BudgetRequest request) {
        if (request.getCategoryId() != null) {
            categoryService.validateCategoryForUser(userId, request.getCategoryId());
        }
        budgetRepository.findByUserIdAndYearAndMonthAndCategoryId(
                userId, request.getYear(), request.getMonth(), request.getCategoryId())
                .ifPresent(b -> {
                    throw new BadRequestException("Budget already exists for this period");
                });
        Budget budget = new Budget();
        budget.setUserId(userId);
        budget.setYear(request.getYear());
        budget.setMonth(request.getMonth());
        budget.setCategoryId(request.getCategoryId());
        budget.setLimitAmount(request.getLimitAmount());
        return toResponse(userId, budgetRepository.save(budget));
    }

    @Transactional
    public BudgetResponse update(Long userId, Long id, BudgetRequest request) {
        Budget budget = budgetRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Budget not found"));
        if (!budget.getUserId().equals(userId)) {
            throw new ResourceNotFoundException("Budget not found");
        }
        budget.setLimitAmount(request.getLimitAmount());
        return toResponse(userId, budgetRepository.save(budget));
    }

    /**
     * Analyzes budget exceed. Loan amount = how much THIS expense adds over budget (incremental),
     * not total amount already over budget from prior spending.
     */
    public BudgetExceedAnalysis analyzeExceed(Long userId, LocalDate expenseDate, Long categoryId,
                                              BigDecimal amount, Long excludeExpenseId) {
        int year = expenseDate.getYear();
        int month = expenseDate.getMonthValue();
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        BudgetExceedAnalysis analysis = new BudgetExceedAnalysis();
        BigDecimal maxLoanNeeded = BigDecimal.ZERO;

        BigDecimal expenseAmount = amount.setScale(2, RoundingMode.HALF_UP);

        for (Budget budget : budgetRepository.findByUserIdAndYearAndMonth(userId, year, month)) {
            if (budget.getCategoryId() != null && !Objects.equals(budget.getCategoryId(), categoryId)) {
                continue;
            }
            BigDecimal spent = spentForBudget(userId, budget, start, end);
            if (excludeExpenseId != null) {
                spent = adjustSpentForExcludedExpense(userId, excludeExpenseId, spent);
            }
            BigDecimal projected = spent.add(expenseAmount);
            if (projected.compareTo(budget.getLimitAmount()) > 0) {
                String label = budget.getCategoryId() == null ? "Overall monthly"
                        : categoryService.getCategoryName(budget.getCategoryId());
                analysis.getWarnings().add(String.format(
                        "%s budget: limit %s, current %s, after this expense %s",
                        label, budget.getLimitAmount(), spent, projected));

                BigDecimal currentOverBudget = spent.subtract(budget.getLimitAmount()).max(BigDecimal.ZERO);
                BigDecimal projectedOverBudget = projected.subtract(budget.getLimitAmount()).max(BigDecimal.ZERO);
                BigDecimal incrementalLoanNeeded = projectedOverBudget.subtract(currentOverBudget)
                        .setScale(2, RoundingMode.HALF_UP);
                if (incrementalLoanNeeded.compareTo(maxLoanNeeded) > 0) {
                    maxLoanNeeded = incrementalLoanNeeded;
                }
            }
        }

        if (!analysis.isExceeded()) {
            return analysis;
        }

        if (maxLoanNeeded.compareTo(expenseAmount) > 0) {
            maxLoanNeeded = expenseAmount;
        }
        maxLoanNeeded = maxLoanNeeded.setScale(2, RoundingMode.HALF_UP);

        analysis.setOverageAmount(maxLoanNeeded);
        User user = userRepository.findById(userId).orElseThrow();
        BigDecimal limit = user.getLoanCreditLimit().setScale(2, RoundingMode.HALF_UP);
        BigDecimal outstanding = user.getLoanOutstanding().setScale(2, RoundingMode.HALF_UP);
        analysis.setLoanCreditLimit(limit);
        analysis.setLoanOutstanding(outstanding);
        analysis.setLoanAvailable(limit.subtract(outstanding).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP));
        analysis.setLoanLimitSet(limit.compareTo(BigDecimal.ZERO) > 0);

        if (!analysis.isLoanLimitSet()) {
            analysis.setScenario(BudgetExceedAnalysis.LOAN_LIMIT_REQUIRED);
        } else if (maxLoanNeeded.compareTo(analysis.getLoanAvailable()) > 0) {
            analysis.setScenario(BudgetExceedAnalysis.LOAN_INSUFFICIENT);
        } else {
            analysis.setScenario(BudgetExceedAnalysis.CONFIRM_WITH_LOAN);
        }
        return analysis;
    }

    private BigDecimal adjustSpentForExcludedExpense(Long userId, Long expenseId, BigDecimal currentSpent) {
        return expenseRepository.findById(expenseId)
                .filter(e -> e.getUserId().equals(userId))
                .map(e -> currentSpent.subtract(e.getAmount()).max(BigDecimal.ZERO))
                .orElse(currentSpent);
    }

    public void checkBudgetsAfterExpense(Long userId, LocalDate expenseDate, Long categoryId,
                                         BigDecimal expenseAmount) {
        int year = expenseDate.getYear();
        int month = expenseDate.getMonthValue();
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        for (Budget budget : budgetRepository.findByUserIdAndYearAndMonth(userId, year, month)) {
            if (budget.getCategoryId() != null && !budget.getCategoryId().equals(categoryId)) {
                continue;
            }
            BigDecimal spentAfter = spentForBudget(userId, budget, start, end);
            BigDecimal contribution = budget.getCategoryId() == null
                    ? expenseAmount
                    : expenseAmount;
            BigDecimal spentBefore = spentAfter.subtract(contribution != null ? contribution : BigDecimal.ZERO);
            if (spentBefore.compareTo(budget.getLimitAmount()) <= 0
                    && spentAfter.compareTo(budget.getLimitAmount()) > 0) {
                String label = budget.getCategoryId() == null ? "Overall"
                        : categoryService.getCategoryName(budget.getCategoryId());
                notificationService.notifyBudgetExhaustedOnce(
                        userId, year, month, label, spentAfter, budget.getLimitAmount());
            }
        }
    }

    public BigDecimal spentForBudget(Long userId, Budget budget, LocalDate start, LocalDate end) {
        if (budget.getCategoryId() == null) {
            return expenseRepository.sumByUserAndDateRange(userId, start, end);
        }
        return expenseRepository.sumByUserCategoryAndDateRange(userId, budget.getCategoryId(), start, end);
    }

    private BudgetResponse toResponse(Long userId, Budget b) {
        YearMonth ym = YearMonth.of(b.getYear(), b.getMonth());
        BigDecimal spent = spentForBudget(userId, b, ym.atDay(1), ym.atEndOfMonth());
        String catName = b.getCategoryId() == null ? "Overall" : categoryService.getCategoryName(b.getCategoryId());
        return BudgetResponse.from(b, catName, spent);
    }

    /**
     * After scheduled monthly reports (1st of month): deduct outstanding loan from the new month's
     * overall budget. Copies previous month's overall limit if the new month has no budget yet.
     */
    @Transactional
    public void applyOutstandingLoanDeductionsForAllUsers(int newYear, int newMonth) {
        for (User user : userRepository.findAll()) {
            if (!user.isEnabled()) {
                continue;
            }
            try {
                applyOutstandingLoanDeductionForUser(user.getId(), newYear, newMonth);
            } catch (Exception ex) {
                // continue for other users
            }
        }
    }

    @Transactional
    public void applyOutstandingLoanDeductionForUser(Long userId, int newYear, int newMonth) {
        User user = userRepository.findById(userId).orElseThrow();
        BigDecimal outstanding = user.getLoanOutstanding().setScale(2, RoundingMode.HALF_UP);
        if (outstanding.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        String dedupePrefix = String.format("Loan deducted from %d/%d budget", newMonth, newYear);
        if (notificationService.hasNotificationStartingWith(
                userId, NotificationType.LOAN_BUDGET_DEDUCTION, dedupePrefix)) {
            return;
        }

        Optional<Budget> newMonthBudget = budgetRepository.findByUserIdAndYearAndMonthAndCategoryId(
                userId, newYear, newMonth, null);
        YearMonth previous = YearMonth.of(newYear, newMonth).minusMonths(1);
        Optional<Budget> previousBudget = budgetRepository.findByUserIdAndYearAndMonthAndCategoryId(
                userId, previous.getYear(), previous.getMonthValue(), null);

        BigDecimal baseLimit;
        Budget budget;
        if (newMonthBudget.isPresent()) {
            budget = newMonthBudget.get();
            baseLimit = budget.getLimitAmount();
        } else if (previousBudget.isPresent()) {
            budget = new Budget();
            budget.setUserId(userId);
            budget.setYear(newYear);
            budget.setMonth(newMonth);
            budget.setCategoryId(null);
            baseLimit = previousBudget.get().getLimitAmount();
        } else {
            return;
        }

        BigDecimal deduction = outstanding.min(baseLimit).setScale(2, RoundingMode.HALF_UP);
        if (deduction.compareTo(BigDecimal.ZERO) <= 0) {
            return;
        }

        BigDecimal newLimit = baseLimit.subtract(deduction).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP);
        budget.setLimitAmount(newLimit);
        budgetRepository.save(budget);

        loanService.repayFromBudgetDeduction(userId, deduction,
                String.format("Auto-repay from %d/%d budget after monthly report", newMonth, newYear));

        user = userRepository.findById(userId).orElseThrow();
        notificationService.notifyLoanDeductedFromBudget(userId, newYear, newMonth,
                deduction, baseLimit, newLimit, user.getLoanOutstanding());
    }
}
