package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerFinancingRequestDTO {

    private BigDecimal financingRequestsId;
    private BigDecimal creditAccountsId;

    private BigDecimal buyerCompanyId;
    private String buyerCompanyName;

    private BigDecimal beneficiaryCompanyId;
    private String beneficiaryCompanyName;

    private BigDecimal branchId;
    private String branchCode;
    private String branchName;

    private BigDecimal creditType;
    private String creditTypeName;

    private BigDecimal status;
    private String statusName;
    private String statusEname;

    private BigDecimal requestedAmount;
    private BigDecimal approvedAmount;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date requestedDueDate;

    private String sepamBaratNumber;
    private String transferType;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createdDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime modifyDate;
}
