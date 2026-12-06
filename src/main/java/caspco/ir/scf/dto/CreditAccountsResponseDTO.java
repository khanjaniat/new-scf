package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreditAccountsResponseDTO {
    
    // Top-level fields (not in list)
    private BigDecimal companyId;
    private BigDecimal scfProgramId;
    private String companyName;
    private String scfProgramCode;
    private String nationalId;
    
    // Summary of amounts grouped by credit type (totalLimit, utilizedAmount, availableAmount)
    private List<CreditTypeSummary> creditAccountsSummary;
    
    // List of credit accounts
    private List<CreditAccountItem> creditAccounts;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreditTypeSummary {
        private BigDecimal creditType;
        private String creditTypeName;
        private String creditTypeEname;
        @Builder.Default
        private BigDecimal totalLimit = BigDecimal.ZERO;
        @Builder.Default
        private BigDecimal utilizedAmount = BigDecimal.ZERO;
        @Builder.Default
        private BigDecimal availableAmount = BigDecimal.ZERO;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CreditAccountItem {
        private BigDecimal creditType;
        private String creditTypeName;
        private String creditTypeEname;
        private BigDecimal branchId;
        private BigDecimal creditPerAssets;
        private String branchName;
        private String branchCode;
        private BigDecimal creditAccountsId;
        @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
        private LocalDateTime createDate;
        private String statusNameUser;
        private String statusNameBranch;
        private BigDecimal status;
        @Builder.Default
        private BigDecimal totalLimit = BigDecimal.ZERO;
        @Builder.Default
        private BigDecimal utilizedAmount = BigDecimal.ZERO;
        @Builder.Default
        private BigDecimal availableAmount = BigDecimal.ZERO;
        private String creditApprovalNo;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date creditApprovalDate;

        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date creditStartDate;
        @JsonFormat(pattern = "yyyy-MM-dd")
        private Date creditEndDate;

        private boolean isExpire;
        private boolean isNotStart;

    }
}

