package caspco.ir.scf.dto.gam.person;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class SaleData {

    @Schema(description = "کد ملی/شناسه ملی")
    String identifierId;

    @Schema(description = "فروش آخرین سال")
    BigDecimal value;

    @Schema(description = "کد شعبه ایجاد کننده/آخرین ویرایش کننده")
    String branchCode;
}
