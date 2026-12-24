package com.bashabondhu.reports.api;
import com.bashabondhu.reports.api.ReportDtos.Snapshot;import com.bashabondhu.reports.application.ReportsService;import java.time.LocalDate;import java.util.UUID;import org.springframework.format.annotation.DateTimeFormat;import org.springframework.security.access.prepost.PreAuthorize;import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/v1/admin/reports") @PreAuthorize("hasRole('ADMIN') or hasAuthority('PERM_REPORT_VIEW')")
public class AdminReportsController{private final ReportsService reports;public AdminReportsController(ReportsService reports){this.reports=reports;}
 @GetMapping public Snapshot report(@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate fromDate,@RequestParam @DateTimeFormat(iso=DateTimeFormat.ISO.DATE)LocalDate toDate,@RequestParam(required=false)UUID locationId,@RequestParam(required=false)UUID serviceId){return reports.report(fromDate,toDate,locationId,serviceId);}
}
