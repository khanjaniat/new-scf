package caspco.ir.scf.dto;

import caspco.ir.scf.model.type.IssuerPaidStatus;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancingRequestDTO {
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
    /**
     * Comma-separated from WORKFLOW_STEP.ALLOWED_ACTIONS (e.g. NEXT,CANCEL)
     */
    private String allowedActions;
    private String actionComment;
    @JsonProperty("isActionComment")
    private boolean actionCommentRequired;
    /**
     * Comma-separated from WORKFLOW_STEP.ALLOWED_ROLES (e.g. USER,BRANCH)
     */
    private String allowedRoles;
    private LocalDateTime createdDate;
    private LocalDateTime modifyDate;
    private BigDecimal approvedAmount;
    private BigDecimal amountPerAssets;
    private String approvedDueDate;
    private String sepamBaratNumber;
    private String callReferenceId;
    private String sepamTrackId;
    private String creditType;
    private BigDecimal creditTypeId;

    private String coreDocNo;
    private String coreGranteeFee;


    private BigDecimal branchId;
    private String branchCode;
    private String branchName;
    private BigDecimal samatInquiry;
    private BigDecimal samcheckInquiry;
//    private BigDecimal buyerSamatInquiry;
//    private BigDecimal buyerSamcheckInquiry;
    private BigDecimal taxInquiryComplete;

    /** true when every invoice for this request has INVOICES_TAX_STATUS = 1 */
    private boolean invoicesTaxInquiryComplete;

    /** true when a row exists in FINANCING_SETTELMENTS for this financing request */
    @Builder.Default
    private boolean settle = false;

    /** Remaining amount from FINANCING_ALLOCATIONS.REMAINING_AMOUNT */
    private BigDecimal remainingAmount;

    private BigDecimal beneficiaryCompanyId;

    private boolean allowEndorsement;

    private String orderName;
    private BigDecimal samatInquiryCount;
    private BigDecimal samcheckInquiryCount;
    private IssuerPaidStatus issuerPaidStatus;
    private String issuerPaidStatusDescription;
//
//    private BigDecimal buyerSamatInquiryCount;
//    private BigDecimal buyerSamcheckInquiryCount;
}

