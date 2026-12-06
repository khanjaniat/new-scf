package caspco.ir.scf.dto.gam.symbol;


import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class GamGetSymbolRequest {

    @NotNull(message = "نوع نماد اجباری است")
    SymbolType symbolType;

    @NotBlank(message = "تاریخ سررسید اجباری است")
    @Size(min = 1, max = 50)
    String maturityDate;

    @NotNull(message = "تعداد اوراق اجباری است")
    BigDecimal requestedSecuritiesCount;
}
