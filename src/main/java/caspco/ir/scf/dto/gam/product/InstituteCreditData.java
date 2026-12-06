package caspco.ir.scf.dto.gam.product;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class InstituteCreditData {

    @Schema(description = "مانده قابل ضمانت")
    String availableCredit;

    @Schema(description = "سقف ضمانت")
    String creditLimit;

    @Schema(description = "ارزش گواهی تسویه نشده")
    Integer outstandingProductsValue;

    @Schema(description = "ارزش گواهی تسویه شده")
    BigDecimal paidProductsValue;
}
