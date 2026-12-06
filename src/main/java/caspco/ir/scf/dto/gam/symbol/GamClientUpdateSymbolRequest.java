package caspco.ir.scf.dto.gam.symbol;


import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class GamClientUpdateSymbolRequest {

    @NotBlank(message = "نماد اجباری است")
    @Size(min = 8, max = 8)
    String symbol;

    @NotNull(message = "تعداد اوراق اجباری است")
    @DecimalMin("0.0")
    @Digits(integer = 15, fraction = 2)
    BigDecimal securitiesCount;

    @NotBlank(message = "کد شعبه بروزرسانی اجباری است")
    @Size(max = 7)
    String branchCode;
}
