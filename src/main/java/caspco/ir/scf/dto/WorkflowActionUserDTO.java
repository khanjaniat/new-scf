package caspco.ir.scf.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * DTO for workflow actions by users
 * Used to process workflow transitions (NEXT, CANCEL, REJECT, BACK)
 * Does not include newAmount and newDueDate (only for branches)
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowActionUserDTO {
    

    @NotNull(message = "شناسه درخواست مالی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;
    
    /**
     * Action type: NEXT, CANCEL, REJECT, BACK
     * NEXT: Move to next step in workflow (automatically determined from transitions)
     * CANCEL: Cancel the workflow
     * REJECT: Reject the request
     * BACK: Go back to previous step
     * Note: EDIT action is not available for users (only for branches)
     */
    @NotBlank(message = "نوع عملیات الزامی است")
    @Pattern(regexp = "^(NEXT|CANCEL|REJECT|BACK|PASS)$",
             message = "نوع عملیات باید یکی از موارد زیر باشد: NEXT, CANCEL, REJECT, BACK,PASS",
             flags = Pattern.Flag.CASE_INSENSITIVE)
    private String actionType;
    

    private String comments;
}

