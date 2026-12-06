package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
public class SearchBaratResponseDTO {
    private BigDecimal financingRequestsId;
    private BigDecimal creditAccountsId;
    private BigDecimal sellerCompanyId;
    private String sellerCompanyName; // Seller company name
    private String sellerNationalId; // Seller company national ID
    private BigDecimal buyerCompanyId; // Buyer company ID (from CreditAccounts.COMPANY_ID)
    private String buyerCompanyName; // Buyer company name
    private String buyerNationalId; // Buyer company national ID
    private BigDecimal requestedAmount;
    private Date requestedDueDate;
    private BigDecimal status; // Financial request status ID
    private String statusDescription; // Financial request status description
    private BigDecimal workflowStatusId; // Workflow step ID (from WorkflowState.currentStepId)
    private String workflowStatusDescription; // Workflow step name/description (from WorkflowStep.stepName)
    private String workflowStatusDescriptionForUser; // Workflow step name/description (from WorkflowStep.stepName)
    private String workflowStateStatus; // Workflow state status (PENDING, IN_PROGRESS, COMPLETED, etc.)

    private LocalDateTime createdDate;
    private LocalDateTime modifyDate;
    private BigDecimal approvedAmount;
    private String approvedDueDate;
    private String sepamBaratNumber;

    private String sepamTrackId;
    private String creditType;
    private BigDecimal creditTypeId;

    private String coreDocNo;
    private String coreGranteeFee;


    private BigDecimal branchId;
    private BigDecimal samatInquiry;
    private BigDecimal samcheckInquiry;

    private BigDecimal taxInquiryComplete;
    private String orderName;
    private BigDecimal samatInquiryCount;
    private BigDecimal samcheckInquiryCount;

    //    private BigDecimal buyerSamatInquiry;
//    private BigDecimal buyerSamcheckInquiry;

//    private BigDecimal buyerSamatInquiryCount;
//    private BigDecimal buyerSamcheckInquiryCount;
}

