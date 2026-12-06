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
public class FinancialRequestAllocationIbanDTO {
    private BigDecimal financingAllocationsId;
    private BigDecimal financingRequestsId;
    private BigDecimal beneficiaryCompanyId;
    private String beneficiaryCompanyName;
    private String iban;
    private BigDecimal originalAmount;
    private BigDecimal remainingAmount;
    private BigDecimal allocationStatus;
    private LocalDateTime createdDate;
    private LocalDateTime modifyDate;
}
