package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowStepUpdateRequestDTO {

    @NotNull(message = "شناسه مرحله گردش کار الزامی است")
    private BigDecimal workflowStepId;

//    @NotBlank(message = "نام مرحله الزامی است")
//    @Size(max = 200, message = "نام مرحله حداکثر ۲۰۰ کاراکتر است")
//    private String stepName;

    @NotBlank(message = "نام مرحله   برای کاربر الزامی است")
    @Size(max = 200, message = "نام مرحله برای کاربر حداکثر ۲۰۰ کاراکتر است")
    private String stepNameForUser;

    @NotNull(message = "وضعیت نیاز به توضیحات تایید الزامی است")
    private Boolean isConfirmComments;

    @Size(max = 200, message = "توضیحات تایید حداکثر ۲۰۰ کاراکتر است")
    private String confirmComments;
}
