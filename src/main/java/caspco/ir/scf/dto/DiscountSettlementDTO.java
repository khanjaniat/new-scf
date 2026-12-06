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
public class DiscountSettlementDTO {


    @NotNull(message = "شناسه درخواست مالی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;


    @NotBlank(message = "مبلغ تایید شده الزامی است")
    @DecimalMin(value = "1000", message = "مبلغ  تایید شده صحیح نیست")
    private String netPayAmount;


}

