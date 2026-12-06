package caspco.ir.scf.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchAddWorkflowConfigRequestDTO {

    @NotNull(message = "شناسه شعبه الزامی است")
    private BigDecimal providerBranchId;

    @NotNull(message = "نوع اعتبار الزامی است")
    @Positive(message = "نوع اعتبار باید بزرگ‌تر از صفر باشد")
    private Integer creditTypeId;

    /** تاییدیه اول همیشه باید فعال باشد. */
    @Builder.Default
    private boolean step1StepId = true;

    @Builder.Default
    private boolean step2StepId = false;

    @Builder.Default
    private boolean step3StepId = false;

    @AssertTrue(message = "تاییدیه اول باید فعال باشد")
    public boolean isStep1RequiredTrue() {
        return step1StepId;
    }

    /**
     * اگر تاییدیه دوم غیرفعال باشد، تاییدیه سوم نمی‌تواند فعال باشد.
     */
    @AssertTrue(message = "در صورت غیرفعال بودن تاییدیه دوم، تاییدیه سوم نمی‌تواند فعال باشد")
    public boolean isStep3AllowedOnlyWhenStep2Enabled() {
        return !step3StepId || step2StepId;
    }
}
