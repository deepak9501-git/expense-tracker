package com.expensetracker.scheduler;

import com.expensetracker.service.BudgetService;
import com.expensetracker.service.ReportService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.YearMonth;

@Component
public class MonthlyReportScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonthlyReportScheduler.class);

    private final ReportService reportService;
    private final BudgetService budgetService;

    public MonthlyReportScheduler(ReportService reportService, BudgetService budgetService) {
        this.reportService = reportService;
        this.budgetService = budgetService;
    }

    /** Runs at 8:00 AM on the 1st day of each month */
    @Scheduled(cron = "0 0 8 1 * *")
    public void generateMonthlyReports() {
        YearMonth previous = YearMonth.from(LocalDate.now()).minusMonths(1);
        YearMonth current = YearMonth.from(LocalDate.now());
        log.info("Generating monthly reports for {}/{}", previous.getMonthValue(), previous.getYear());
        reportService.generateForAllUsers(previous.getYear(), previous.getMonthValue());
        log.info("Applying outstanding loan deductions to {}/{} budgets", current.getMonthValue(), current.getYear());
        budgetService.applyOutstandingLoanDeductionsForAllUsers(current.getYear(), current.getMonthValue());
    }
}
