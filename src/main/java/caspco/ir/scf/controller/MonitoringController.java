package caspco.ir.scf.controller;

import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.monitor.MonitorSummaryDTO;
import caspco.ir.scf.monitor.HttpCallMetricsCollector;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final HttpCallMetricsCollector metricsCollector;

    @GetMapping("/summary")
    @Operation(
            summary = "خلاصه مانیتورینگ HTTP (۱ و ۱۰ دقیقه اخیر)",
            security = @SecurityRequirement(name = "monitorBasicAuth")
    )
    public ResponseEntity<BaseResponse<MonitorSummaryDTO>> getSummary() {
        return ResponseEntity.ok(BaseResponse.success(metricsCollector.buildMonitorSummary()));
    }
}
