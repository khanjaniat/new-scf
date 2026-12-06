package caspco.ir.scf.controller;

import caspco.ir.scf.dto.system.DiscountInquiryRequest;
import caspco.ir.scf.dto.system.DiscountInquiryResponse;
import caspco.ir.scf.dto.system.SettlementInquiryRequest;
import caspco.ir.scf.dto.system.SettlementInquiryResponse;
import caspco.ir.scf.service.SettlementInquiryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/system/v1/settlement")
@RequiredArgsConstructor
public class SystemSettlementController {

    private final SettlementInquiryService settlementInquiryService;

    @PostMapping("/inquiry")
    @Operation(
            summary = "استعلام کر برای تسویه برات های سررسیده شده",
            security = @SecurityRequirement(name = "systemBasicAuth")
    )
    public ResponseEntity<SettlementInquiryResponse> inquiry(
            @Valid @RequestBody SettlementInquiryRequest request) {
        return ResponseEntity.ok(settlementInquiryService.inquiry(request));
    }

    @PostMapping("/discountInquiry")
    @Operation(
            summary = "استعلام کر برای تسویه برات های تنزیل  شده",
            security = @SecurityRequirement(name = "systemBasicAuth")
    )
    public ResponseEntity<DiscountInquiryResponse> discountInquiry(
            @Valid @RequestBody DiscountInquiryRequest request) {
        return ResponseEntity.ok(settlementInquiryService.discountInquiry(request));
    }
}
