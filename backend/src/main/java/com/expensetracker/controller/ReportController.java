package com.expensetracker.controller;

import com.expensetracker.dto.MonthlyReportResponse;
import com.expensetracker.entity.MonthlyReport;
import com.expensetracker.security.SecurityUtils;
import com.expensetracker.service.ReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping
    public List<MonthlyReportResponse> list() {
        return reportService.listForUser(SecurityUtils.currentUserId());
    }

    @PostMapping("/generate")
    public ResponseEntity<MonthlyReportResponse> generate(@RequestParam int year, @RequestParam int month) {
        return ResponseEntity.ok(reportService.generateForUser(SecurityUtils.currentUserId(), year, month));
    }

    /** Download CSV for a month without saving a report or sending notifications. */
    @GetMapping("/export/csv")
    public ResponseEntity<byte[]> exportCsv(@RequestParam int year, @RequestParam int month) {
        Long userId = SecurityUtils.currentUserId();
        byte[] csv = reportService.exportCsvForPeriod(userId, year, month);
        return csvResponse(ReportService.csvFilename(year, month), csv);
    }

    /** Download CSV for a previously generated report. */
    @GetMapping("/{id}/export/csv")
    public ResponseEntity<byte[]> exportCsvById(@PathVariable Long id) {
        Long userId = SecurityUtils.currentUserId();
        MonthlyReport report = reportService.getOwnedReport(userId, id);
        byte[] csv = reportService.exportCsvForPeriod(userId, report.getYear(), report.getMonth());
        return csvResponse(ReportService.csvFilename(report.getYear(), report.getMonth()), csv);
    }

    private static ResponseEntity<byte[]> csvResponse(String filename, byte[] csv) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8));
        headers.setContentDispositionFormData("attachment", filename);
        headers.setContentLength(csv.length);
        return ResponseEntity.ok().headers(headers).body(csv);
    }
}
