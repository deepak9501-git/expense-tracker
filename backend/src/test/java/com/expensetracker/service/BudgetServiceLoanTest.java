package com.expensetracker.service;

import com.expensetracker.dto.BudgetExceedAnalysis;
import com.expensetracker.entity.Budget;
import com.expensetracker.entity.User;
import com.expensetracker.repository.BudgetRepository;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BudgetServiceLoanTest {

    @Mock
    BudgetRepository budgetRepository;
    @Mock
    ExpenseRepository expenseRepository;
    @Mock
    CategoryService categoryService;
    @Mock
    NotificationService notificationService;
    @Mock
    UserRepository userRepository;

    @InjectMocks
    BudgetService budgetService;

    private static final Long USER_ID = 1L;
    private static final Long CATEGORY_ID = 10L;
    private final LocalDate june = LocalDate.of(2026, 6, 15);

    @BeforeEach
    void setupUser() {
        User user = new User();
        user.setId(USER_ID);
        user.setLoanCreditLimit(new BigDecimal("500"));
        user.setLoanOutstanding(new BigDecimal("200"));
        when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user));
    }

    @Test
    void secondExpense300_whenAlready200Over_shouldBeEligible() {
        Budget overall = overallBudget(1000);
        when(budgetRepository.findByUserIdAndYearAndMonth(USER_ID, 2026, 6))
                .thenReturn(Collections.singletonList(overall));
        when(expenseRepository.sumByUserAndDateRange(eq(USER_ID), any(), any()))
                .thenReturn(new BigDecimal("1200"));

        BudgetExceedAnalysis analysis = budgetService.analyzeExceed(
                USER_ID, june, CATEGORY_ID, new BigDecimal("300"), null);

        assertEquals(0, new BigDecimal("300").compareTo(analysis.getOverageAmount()));
        assertEquals(0, new BigDecimal("300").compareTo(analysis.getLoanAvailable()));
        assertEquals(BudgetExceedAnalysis.CONFIRM_WITH_LOAN, analysis.getScenario());
    }

    @Test
    void secondExpense301_whenAlready200Over_shouldBeInsufficient() {
        Budget overall = overallBudget(1000);
        when(budgetRepository.findByUserIdAndYearAndMonth(USER_ID, 2026, 6))
                .thenReturn(Collections.singletonList(overall));
        when(expenseRepository.sumByUserAndDateRange(eq(USER_ID), any(), any()))
                .thenReturn(new BigDecimal("1200"));

        BudgetExceedAnalysis analysis = budgetService.analyzeExceed(
                USER_ID, june, CATEGORY_ID, new BigDecimal("301"), null);

        assertEquals(0, new BigDecimal("301").compareTo(analysis.getOverageAmount()));
        assertEquals(BudgetExceedAnalysis.LOAN_INSUFFICIENT, analysis.getScenario());
    }

    @Test
    void firstExpense1200_shouldNeedOnly200Loan() {
        Budget overall = overallBudget(1000);
        when(budgetRepository.findByUserIdAndYearAndMonth(USER_ID, 2026, 6))
                .thenReturn(Collections.singletonList(overall));
        when(expenseRepository.sumByUserAndDateRange(eq(USER_ID), any(), any()))
                .thenReturn(BigDecimal.ZERO);

        BudgetExceedAnalysis analysis = budgetService.analyzeExceed(
                USER_ID, june, CATEGORY_ID, new BigDecimal("1200"), null);

        assertEquals(0, new BigDecimal("200").compareTo(analysis.getOverageAmount()));
        assertEquals(BudgetExceedAnalysis.CONFIRM_WITH_LOAN, analysis.getScenario());
    }

    @Test
    void strictCategoryBudget_shouldNotInflateAboveExpenseAmount() {
        Budget overall = overallBudget(1000);
        Budget food = categoryBudget(CATEGORY_ID, 500);
        when(budgetRepository.findByUserIdAndYearAndMonth(USER_ID, 2026, 6))
                .thenReturn(java.util.Arrays.asList(overall, food));
        when(expenseRepository.sumByUserAndDateRange(eq(USER_ID), any(), any()))
                .thenReturn(new BigDecimal("1200"));
        when(expenseRepository.sumByUserCategoryAndDateRange(eq(USER_ID), eq(CATEGORY_ID), any(), any()))
                .thenReturn(new BigDecimal("1200"));

        BudgetExceedAnalysis analysis = budgetService.analyzeExceed(
                USER_ID, june, CATEGORY_ID, new BigDecimal("300"), null);

        assertEquals(0, new BigDecimal("300").compareTo(analysis.getOverageAmount()));
        assertEquals(BudgetExceedAnalysis.CONFIRM_WITH_LOAN, analysis.getScenario());
    }

    private static Budget overallBudget(int limit) {
        Budget b = new Budget();
        b.setUserId(USER_ID);
        b.setYear(2026);
        b.setMonth(6);
        b.setCategoryId(null);
        b.setLimitAmount(new BigDecimal(limit));
        return b;
    }

    private static Budget categoryBudget(Long categoryId, int limit) {
        Budget b = new Budget();
        b.setUserId(USER_ID);
        b.setYear(2026);
        b.setMonth(6);
        b.setCategoryId(categoryId);
        b.setLimitAmount(new BigDecimal(limit));
        return b;
    }
}
