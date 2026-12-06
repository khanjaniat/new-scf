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
public class FinancialRequestTransferLogDTO {
    private BigDecimal financingTransfersId;
    private BigDecimal financingRequestId;
    private BigDecimal fromAllocationId;
    private BigDecimal fromCompanyId;
    private String fromCompanyName;
    private BigDecimal toSellerId;
    private String toSellerName;
    private BigDecimal branchId;
    private String branchCode;
    private String branchName;
    private BigDecimal transferAmount;
    private LocalDateTime transferDate;
}
