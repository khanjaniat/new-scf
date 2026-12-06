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
public class CustomerCreditRequestDTO {

    private BigDecimal creditRequestId;
    private BigDecimal companyId;
    private String companyName;
    private String nationalId;
    private BigDecimal branchId;

    private BigDecimal creditType;
    private String creditTypeName;

    private BigDecimal status;
    private String statusName;
    private String statusNameBranch;

    private BigDecimal creditRequestType;
    private String creditRequestTypeName;

    private BigDecimal requestAmount;
    private BigDecimal userRequestAmount;
    private BigDecimal totalLimit;
    private BigDecimal utilizedAmount;
    private BigDecimal availableAmount;

    private String creditApprovalNo;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date creditApprovalDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date startDate;

    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date endDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;
}
