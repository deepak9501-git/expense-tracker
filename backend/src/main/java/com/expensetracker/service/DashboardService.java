package com.expensetracker.service;

import com.expensetracker.dto.DashboardSummary;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.Category;
import com.expensetracker.entity.Expense;
import com.expensetracker.repository.BudgetRepository;
import com.expensetracker.repository.CategoryRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class DashboardService {

    private final ExpenseRepository expenseRepository;
    private final BudgetRepository budgetRepository;
    private final CategoryRepository categoryRepository;
    private final NotificationService notificationService;
    private final UserRepository userRepository;

    public DashboardService(ExpenseRepository expenseRepository,
                            BudgetRepository budgetRepository,
                            CategoryRepository categoryRepository,
                            NotificationService notificationService,
                            UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.budgetRepository = budgetRepository;
        this.categoryRepository = categoryRepository;
        this.notificationService = notificationService;
        this.userRepository = userRepository;
    }

    public DashboardSummary getSummary(Long userId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        DashboardSummary summary = new DashboardSummary();
        summary.setYear(year);
        summary.setMonth(month);
        summary.setTotalSpent(expenseRepository.sumByUserAndDateRange(userId, start, end));
        summary.setUnreadNotifications(notificationService.unreadCount(userId));

        userRepository.findById(userId).ifPresent(user -> {
            summary.setLoanCreditLimit(user.getLoanCreditLimit());
            summary.setLoanOutstanding(user.getLoanOutstanding());
            summary.setLoanAvailable(user.getLoanCreditLimit()
                    .subtract(user.getLoanOutstanding()).max(BigDecimal.ZERO));
        });

        Optional<Budget> overall = budgetRepository.findByUserIdAndYearAndMonth(userId, year, month).stream()
                .filter(b -> b.getCategoryId() == null)
                .findFirst();
        if (overall.isPresent()) {
            summary.setOverallBudgetLimit(overall.get().getLimitAmount());
            summary.setBudgetExceeded(summary.getTotalSpent().compareTo(overall.get().getLimitAmount()) > 0);
        }

        List<Expense> expenses = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByAmountDesc(userId, start, end);
        Map<Long, DashboardSummary.CategorySpend> map = new HashMap<>();
        for (Expense e : expenses) {
            map.compute(e.getCategoryId(), (catId, existing) -> {
                if (existing == null) {
                    String name = categoryRepository.findById(catId).map(Category::getName).orElse("Unknown");
                    return new DashboardSummary.CategorySpend(catId, name, e.getAmount());
                }
                existing.setAmount(existing.getAmount().add(e.getAmount()));
                return existing;
            });
        }
        summary.setByCategory(List.copyOf(map.values()));
        return summary;
    }
}
