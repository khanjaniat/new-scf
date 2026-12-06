package caspco.ir.scf.dto.gam.symbol;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Data;
import lombok.Value;
import lombok.experimental.SuperBuilder;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Data
@SuperBuilder
@Jacksonized
public class SymbolData {

    @Schema(description = "نوع اشخاص")
    Integer type;

    @Schema(description = "کد ملی/شناسه ملی")
    String symbol;

    @Schema(description = "تاریخ سررسید")
    String maturityDate;

    @Schema(description = "تعداد اوراق")
    BigDecimal securitiesCount;

    @Schema(description = "کد شعبه ایجاد کننده")
    String branchCode;
}
