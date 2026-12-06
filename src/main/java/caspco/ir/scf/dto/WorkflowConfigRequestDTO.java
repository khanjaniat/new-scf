package caspco.ir.scf.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WorkflowConfigRequestDTO {


    @NotNull(message = "شناسه شعبه الزامی است")
    private BigDecimal providerBranchId;


    private CreditType creditTypeId;


    private boolean step1StepId;
    private boolean step2StepId;
    private boolean step3StepId;

}
