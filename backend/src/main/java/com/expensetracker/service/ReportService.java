package com.expensetracker.service;

import com.expensetracker.dto.MonthlyReportResponse;
import com.expensetracker.entity.*;
import com.expensetracker.exception.BadRequestException;
import com.expensetracker.exception.ResourceNotFoundException;
import com.expensetracker.repository.ExpenseRepository;
import com.expensetracker.repository.MonthlyReportRepository;
import com.expensetracker.repository.UserRepository;
import com.expensetracker.util.CurrencyConstants;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReportService {

    private final MonthlyReportRepository reportRepository;
    private final ExpenseRepository expenseRepository;
    private final CategoryService categoryService;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public ReportService(MonthlyReportRepository reportRepository,
                         ExpenseRepository expenseRepository,
                         CategoryService categoryService,
                         UserRepository userRepository,
                         NotificationService notificationService) {
        this.reportRepository = reportRepository;
        this.expenseRepository = expenseRepository;
        this.categoryService = categoryService;
        this.userRepository = userRepository;
        this.notificationService = notificationService;
    }

    public List<MonthlyReportResponse> listForUser(Long userId) {
        return reportRepository.findByUserIdOrderByYearDescMonthDesc(userId).stream()
                .map(MonthlyReportResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional
    public MonthlyReportResponse generateForUser(Long userId, int year, int month) {
        if (reportRepository.findByUserIdAndYearAndMonth(userId, year, month).isPresent()) {
            return reportRepository.findByUserIdAndYearAndMonth(userId, year, month)
                    .map(MonthlyReportResponse::from)
                    .orElseThrow();
        }
        MonthlyReport report = buildReport(userId, year, month);
        report = reportRepository.save(report);

        User user = userRepository.findById(userId).orElseThrow();
        String period = month + "/" + year;
        String shortMsg = "Your monthly expense report for " + period + " is ready. Total: " + report.getTotalAmount();
        String emailBody = buildPlainTextReportEmail(user, report);
        byte[] csv = exportCsvForPeriod(userId, year, month);
        String csvName = csvFilename(year, month);
        notificationService.notifyUserWithEmailAttachment(userId, shortMsg, NotificationType.MONTHLY_REPORT,
                "Monthly Expense Report - " + period, emailBody, csvName, csv);

        return MonthlyReportResponse.from(report);
    }

    public byte[] exportCsvForPeriod(Long userId, int year, int month) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        BigDecimal total = expenseRepository.sumByUserAndDateRange(userId, start, end);
        List<Expense> expenses = new ArrayList<>(
                expenseRepository.findByUserIdAndExpenseDateBetweenOrderByAmountDesc(userId, start, end));
        expenses.sort(Comparator.comparing(Expense::getExpenseDate));
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        for (Expense e : expenses) {
            String cat = categoryService.getCategoryName(e.getCategoryId());
            byCategory.merge(cat, e.getAmount(), BigDecimal::add);
        }
        String csv = buildCsvContent(user, year, month, total, byCategory, expenses);
        return csv.getBytes(StandardCharsets.UTF_8);
    }

    public byte[] exportCsvByReportId(Long userId, Long reportId) {
        MonthlyReport report = getOwnedReport(userId, reportId);
        return exportCsvForPeriod(userId, report.getYear(), report.getMonth());
    }

    public MonthlyReport getOwnedReport(Long userId, Long reportId) {
        return reportRepository.findById(reportId)
                .filter(r -> r.getUserId().equals(userId))
                .orElseThrow(() -> new ResourceNotFoundException("Report not found"));
    }

    public static String csvFilename(int year, int month) {
        return String.format("expense-report-%d-%02d.csv", year, month);
    }

    @Transactional
    public void generateForAllUsers(int year, int month) {
        for (User user : userRepository.findAll()) {
            if (!user.isEnabled()) {
                continue;
            }
            if (reportRepository.findByUserIdAndYearAndMonth(user.getId(), year, month).isEmpty()) {
                try {
                    MonthlyReport report = buildReport(user.getId(), year, month);
                    reportRepository.save(report);
                    String period = month + "/" + year;
                    String shortMsg = "Your monthly expense report for " + period + " is ready. Total: "
                            + report.getTotalAmount();
                    String emailBody = buildPlainTextReportEmail(user, report);
                    byte[] csv = exportCsvForPeriod(user.getId(), year, month);
                    notificationService.notifyUserWithEmailAttachment(user.getId(), shortMsg,
                            NotificationType.MONTHLY_REPORT, "Monthly Expense Report - " + period,
                            emailBody, csvFilename(year, month), csv);
                } catch (Exception ex) {
                    // continue for other users
                }
            }
        }
    }

    private MonthlyReport buildReport(Long userId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();
        BigDecimal total = expenseRepository.sumByUserAndDateRange(userId, start, end);

        List<Expense> expenses = expenseRepository.findByUserIdAndExpenseDateBetweenOrderByAmountDesc(userId, start, end);
        Map<String, BigDecimal> byCategory = new LinkedHashMap<>();
        List<Map<String, Object>> topExpenses = new ArrayList<>();

        for (Expense e : expenses) {
            String cat = categoryService.getCategoryName(e.getCategoryId());
            byCategory.merge(cat, e.getAmount(), BigDecimal::add);
            if (topExpenses.size() < 5) {
                Map<String, Object> row = new HashMap<>();
                row.put("date", e.getExpenseDate().toString());
                row.put("category", cat);
                row.put("amount", e.getAmount());
                row.put("description", e.getDescription());
                topExpenses.add(row);
            }
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("year", year);
        summary.put("month", month);
        summary.put("total", total);
        summary.put("byCategory", byCategory);
        summary.put("topExpenses", topExpenses);
        summary.put("expenseCount", expenses.size());

        MonthlyReport report = new MonthlyReport();
        report.setUserId(userId);
        report.setYear(year);
        report.setMonth(month);
        report.setTotalAmount(total);
        try {
            report.setSummaryJson(objectMapper.writeValueAsString(summary));
        } catch (JsonProcessingException e) {
            throw new BadRequestException("Failed to build report");
        }
        return report;
    }

    private String buildPlainTextReportEmail(User user, MonthlyReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("Hello ").append(user.getName()).append(",\n\n");
        sb.append("Your monthly expense report for ")
                .append(report.getMonth()).append("/").append(report.getYear()).append(" is ready.\n\n");
        sb.append("Total spent: ").append(CurrencyConstants.format(report.getTotalAmount())).append("\n");

        try {
            JsonNode summary = objectMapper.readTree(report.getSummaryJson());
            int count = summary.path("expenseCount").asInt(0);
            sb.append("Number of expenses: ").append(count).append("\n\n");

            sb.append("Spending by category:\n");
            JsonNode byCategory = summary.path("byCategory");
            if (byCategory.isObject() && byCategory.size() > 0) {
                byCategory.fields().forEachRemaining(entry ->
                        sb.append("  • ").append(entry.getKey()).append(": ")
                                .append(CurrencyConstants.SYMBOL)
                                .append(entry.getValue().asText()).append("\n"));
            } else {
                sb.append("  (none)\n");
            }

            sb.append("\nTop expenses:\n");
            JsonNode top = summary.path("topExpenses");
            if (top.isArray() && top.size() > 0) {
                for (JsonNode row : top) {
                    sb.append("  • ").append(row.path("date").asText())
                            .append(" | ").append(row.path("category").asText())
                            .append(" | ").append(CurrencyConstants.SYMBOL)
                            .append(row.path("amount").asText());
                    if (row.hasNonNull("description") && !row.path("description").asText().isBlank()) {
                        sb.append(" — ").append(row.path("description").asText());
                    }
                    sb.append("\n");
                }
            } else {
                sb.append("  (none)\n");
            }
        } catch (JsonProcessingException e) {
            sb.append("\n(Category breakdown unavailable.)\n");
        }

        sb.append("\nThe full expense list is attached as a CSV file.\n\n— Expense Tracker");
        return sb.toString();
    }

    private String buildCsvContent(User user, int year, int month, BigDecimal total,
                                   Map<String, BigDecimal> byCategory, List<Expense> expenses) {
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM so Excel opens special characters correctly
        sb.append("Monthly Expense Report\n");
        sb.append("User,").append(csvCell(user.getEmail())).append('\n');
        sb.append("Period,").append(month).append('/').append(year).append('\n');
        sb.append("Total,").append(total).append('\n');
        sb.append("Expense count,").append(expenses.size()).append("\n\n");

        sb.append("Spending by category\n");
        sb.append("Category,Amount\n");
        for (Map.Entry<String, BigDecimal> entry : byCategory.entrySet()) {
            sb.append(csvCell(entry.getKey())).append(',').append(entry.getValue()).append('\n');
        }
        sb.append('\n');

        sb.append("All expenses\n");
        sb.append("Date,Category,Amount,Payment method,Description\n");
        for (Expense e : expenses) {
            sb.append(e.getExpenseDate()).append(',')
                    .append(csvCell(categoryService.getCategoryName(e.getCategoryId()))).append(',')
                    .append(e.getAmount()).append(',')
                    .append(e.getPaymentMethod()).append(',')
                    .append(csvCell(e.getDescription() != null ? e.getDescription() : ""))
                    .append('\n');
        }
        return sb.toString();
    }

    private static String csvCell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        if (value.contains(",") || value.contains("\"") || value.contains("\n") || value.contains("\r")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
