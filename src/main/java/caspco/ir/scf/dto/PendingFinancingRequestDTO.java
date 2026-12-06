package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PendingFinancingRequestDTO {
    
    private BigDecimal financingRequestsId;
    private BigDecimal creditAccountsId;
    
    // Buyer company information
    private BigDecimal buyerCompanyId;
    private String buyerCompanyName;
    
    // Seller company information
    private BigDecimal sellerCompanyId;
    private String sellerCompanyName;
    
    // Request information
    private BigDecimal requestedAmount;
    private Date requestedDueDate;
    
    // Approved/Confirmed information
    private BigDecimal approvedAmount;
    private Date approvedDueDate;
    
    // Status and metadata
    private BigDecimal status;
    private String statusName;
    private LocalDateTime createdDate;
    private String callReferenceId;
    private String subActionType;
    
    // SEPAM information
    private String sepamBaratNumber; // SEPAM_BARAT_NUMBER
    private String sepamTrackId; // SEPAM_TRACK_ID
    
    // Workflow information
    private BigDecimal currentStepId;
    private String currentStepCode;
    private String currentStepName;
    private String currentStepNameForUser;
    private String workflowStatus; // PENDING, COMPLETED, CANCELLED
    private LocalDateTime workflowModifyDate;
    
    // Allowed actions for current user
    private List<String> allowedActions;
    private String actionComment;

    @JsonProperty("isActionComment")
    private boolean actionCommentRequired;


    private String pendingForRole;
}

