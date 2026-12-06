package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CreditRequestResponseDTO {
    private BigDecimal creditType;
    private BigDecimal requestAmount;
    private BigDecimal userRequestAmount;
    private BigDecimal branchId;
    private BigDecimal creditRequestId;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;

//    @JsonFormat(pattern = "yyyy-MM-dd")
//    private LocalDateTime approvalDate;
//
//    @JsonFormat(pattern = "yyyy-MM-dd")
//    private LocalDateTime startDate;
//
//    @JsonFormat(pattern = "yyyy-MM-dd")
//    private LocalDateTime endDate;


    private BigDecimal companyId;
    private BigDecimal scfProgramId;
    private String companyName;
    private String scfProgramCode;
    private String nationalId;
    private String buyerCompanyName;
    private String buyerNationalId;
    private String sellerCompanyName;
    private String sellerNationalId;
    private String statusNameUser;
    private String statusNameBranch;
    private BigDecimal status;

    // Sums from CREDIT_ACCOUNTS table
    private BigDecimal creditAccountsTotalLimit;
    private BigDecimal creditAccountsUtilizedAmount;
    private BigDecimal creditAccountsAvailableAmount;

    // Count of records in CREDIT_ACCOUNTS table
    private Long creditAccountsCount;
    private BigDecimal creditRequestType;
    private String creditRequestTypeName;

    private BigDecimal creditype;
    private String creditTypeName;
    private String rejectMessage;


    private BigDecimal samatInquiryCount;
    private BigDecimal samcheckInquiryCount;
    private BigDecimal samatInquiry;
    private BigDecimal samcheckInquiry;
}

