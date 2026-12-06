package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancialRequestSettlementHistoryDTO {
    private BigDecimal financingRequestId;
    private BigDecimal status;
    private String statusName;
    private BigDecimal originalAmount;
    private BigDecimal remainingAmount;
    private List<FinancialRequestHistoryItemDTO> discountHistory;
    private List<FinancialRequestHistoryItemDTO> transferHistory;
    private List<FinancialRequestAllocationHistoryItemDTO> allocationHistory;
    private List<FinancialRequestTransferLogDTO> transferLogs;
}
