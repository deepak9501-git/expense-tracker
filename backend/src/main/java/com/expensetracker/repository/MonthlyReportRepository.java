package com.expensetracker.repository;

import com.expensetracker.entity.MonthlyReport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MonthlyReportRepository extends JpaRepository<MonthlyReport, Long> {
    List<MonthlyReport> findByUserIdOrderByYearDescMonthDesc(Long userId);
    Optional<MonthlyReport> findByUserIdAndYearAndMonth(Long userId, int year, int month);
}
