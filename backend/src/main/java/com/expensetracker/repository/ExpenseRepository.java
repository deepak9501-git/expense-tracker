package com.expensetracker.repository;

import com.expensetracker.entity.Expense;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    Page<Expense> findByUserIdOrderByExpenseDateDesc(Long userId, Pageable pageable);

    @Query("SELECT e FROM Expense e WHERE e.userId = :userId " +
           "AND (:from IS NULL OR e.expenseDate >= :from) " +
           "AND (:to IS NULL OR e.expenseDate <= :to) " +
           "AND (:categoryId IS NULL OR e.categoryId = :categoryId) " +
           "ORDER BY e.expenseDate DESC")
    Page<Expense> search(
            @Param("userId") Long userId,
            @Param("from") LocalDate from,
            @Param("to") LocalDate to,
            @Param("categoryId") Long categoryId,
            Pageable pageable);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.userId = :userId " +
           "AND e.expenseDate >= :start AND e.expenseDate <= :end")
    BigDecimal sumByUserAndDateRange(
            @Param("userId") Long userId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e WHERE e.userId = :userId " +
           "AND e.categoryId = :categoryId AND e.expenseDate >= :start AND e.expenseDate <= :end")
    BigDecimal sumByUserCategoryAndDateRange(
            @Param("userId") Long userId,
            @Param("categoryId") Long categoryId,
            @Param("start") LocalDate start,
            @Param("end") LocalDate end);

    List<Expense> findByUserIdAndExpenseDateBetweenOrderByAmountDesc(
            Long userId, LocalDate start, LocalDate end);
}
