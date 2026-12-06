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


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowActionBranchDTO {


    @NotNull(message = "شناسه درخواست مالی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;

    /**
     * Action type: NEXT, CANCEL, REJECT, EDIT, BACK
     * NEXT: Move to next step in workflow
     * CANCEL: Cancel the workflow
     * REJECT: Reject the request
     * EDIT: Edit amount/date and move to next step
     * BACK: Go back to previous step
     */
    @NotBlank(message = "نوع عملیات الزامی است")
    @Pattern(regexp = "^(NEXT|CANCEL|REJECT|EDIT|EDITDISCOUNT|BACK,PASS)$",
             message = "نوع عملیات باید یکی از موارد زیر باشد: NEXT, CANCEL, REJECT, EDIT,EDITDISCOUNT, PASS,BACK",
             flags = Pattern.Flag.CASE_INSENSITIVE)
    private String actionType;


    private String comments;

    /**
     * New amount (for EDIT action only)
     * Optional - only used when actionType is EDIT and amount needs to be changed
     * Ignored for other action types
     */
//    @DecimalMin(value = "1000", message = "مبلغ صحیح نیست")
//    private BigDecimal newAmount;
//
    /**
     * New due date in Shamsi format YYYY/MM/DD (for EDIT action only)
     * Optional - only used when actionType is EDIT and due date needs to be changed
     * Ignored for other action types
     */
//    @Pattern(regexp = "^\\d{4}/\\d{2}/\\d{2}$",
//             message = "فرمت تاریخ سررسید جدید باید YYYY/MM/DD باشد (شمسی)",
//             flags = Pattern.Flag.CASE_INSENSITIVE)
//    private String newDueDate;


    @NotBlank(message = "شماره سند کر الزامی است")
    private String garanteeNo;

    @NotBlank(message = "مبلغ ضمانت نامه کر الزامی است")
    @DecimalMin(value = "0", message = "مبلغ ضمانت نامه کر صحیح نیست")
    private String garanteeAmount;


}

