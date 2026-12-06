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
public class WorkflowActionDiscountDTO {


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
    @Pattern(regexp = "^(NEXT|CANCEL|REJECT|EDIT|EDITDISCOUNT|BACK|PASS)$",
            message = "نوع عملیات باید یکی از موارد زیر باشد: NEXT, CANCEL, REJECT, EDIT, EDITDISCOUNT, PASS, BACK",
            flags = Pattern.Flag.CASE_INSENSITIVE)
    private String actionType;


    private String comments;


    @DecimalMin(value = "1000", message = "مبلغ صحیح نیست")
    private BigDecimal newAmount;


}

