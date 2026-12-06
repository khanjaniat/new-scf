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
public class WorkflowStepScfParamUpsertRequestDTO {

    @NotNull(message = "شناسه مرحله گردش کار الزامی است")
    private BigDecimal workflowStepId;

    @NotBlank(message = "مقدار پارامتر الزامی است")
    @Size(max = 512, message = "مقدار پارامتر حداکثر ۵۱۲ کاراکتر است")
    private String value;

    @NotNull(message = "وضعیت فعال بودن پارامتر الزامی است")
    private Integer isEnable;

    @NotBlank(message = "توضیحات پارامتر الزامی است")
    @Size(max = 500, message = "توضیحات پارامتر حداکثر ۵۰۰ کاراکتر است")
    private String description;
}
