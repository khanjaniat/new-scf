package caspco.ir.scf.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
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
public class CreditRequestDTO {

    @NotNull(message = "نوع اعتبار الزامی میباشد")
    private CreditType creditType;

    @NotNull(message = "مبلغ الزامی میباشد")
    @DecimalMin(value = "10000", message = "مبلغ باید بیشتر از 10000 باشد")
    @Digits(integer = 15, fraction = 0, message = "مبلغ باید حداکثر 15 رقم صحیح داشته باشد")
    private BigDecimal amount;

    @NotNull(message = "شعبه الزامی میباشد")
    @Positive(message = "شناسه شعبه باید عدد مثبت باشد")
    private BigDecimal branchId;
}
