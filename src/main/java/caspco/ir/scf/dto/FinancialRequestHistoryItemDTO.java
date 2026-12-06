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
public class FinancialRequestHistoryItemDTO {
    private BigDecimal financingRequestId;
    private BigDecimal beneficiaryCompanyId;
    private String beneficiaryCompanyName;
    private BigDecimal creditType;
    private String creditTypeName;
    private BigDecimal status;
    private String statusName;
    private BigDecimal requestedAmount;
    private BigDecimal originalAmount;
    private BigDecimal remainingAmount;
    private String transferType;
    private LocalDateTime createdDate;
}
