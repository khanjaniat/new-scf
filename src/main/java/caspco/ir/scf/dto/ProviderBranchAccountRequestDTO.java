package caspco.ir.scf.dto;

import jakarta.validation.constraints.DecimalMin;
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
public class ProviderBranchAccountRequestDTO {

    @NotNull(message = "شناسه شعبه الزامی است")
    @DecimalMin(value = "1", message = "شناسه شعبه نامعتبر است")
    private BigDecimal providerBranchId;

    @NotBlank(message = "شماره شبا الزامی است")
    @Size(min = 26, max = 26, message = "شماره شبا باید 26 کاراکتر باشد")
    private String branchIban;

    @NotNull(message = "نوع اعتبار الزامی است")
    @DecimalMin(value = "1", message = "نوع اعتبار نامعتبر است")
    private BigDecimal creditType;
}
