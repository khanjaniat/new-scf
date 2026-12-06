package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialRequestAllocationHistoryItemDTO {
    private BigDecimal financingAllocationsId;
    private BigDecimal financingRequestsId;
    private BigDecimal beneficiaryCompanyId;
    private String beneficiaryCompanyName;
    private BigDecimal originalAmount;
    private BigDecimal remainingAmount;
    private BigDecimal allocationStatus;
    private BigDecimal parentAllocationId;
    private BigDecimal rootAllocationId;
    private BigDecimal levelNo;
    private LocalDateTime createdDate;
    private LocalDateTime modifyDate;
}
