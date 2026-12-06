package caspco.ir.scf.dto.gam.symbol;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class GamCreateSymbolRequest {

    @NotNull(message = "نوع نماد اجباری است")
    Integer symbolType;

    @NotBlank(message = "تاریخ سررسید اجباری است")
    @Size(min = 1, max = 8)
            @Pattern(regexp = "^(14)\\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\\d|3[01])$",
            message = "فرمت تاریخ باید به صورت yyyyMMdd باشد")
    String maturityDate;

    @NotNull(message = "تعداد اوراق اجباری است")
    @Positive(message = "تعداد اوراق باید بزرگتر از صفر باشد")
    BigDecimal securitiesCount;

    @NotBlank(message = "کد شعبه ایجاد کننده اجباری است")
    @Size(min = 1, max = 7)
    String branchCode;
}
