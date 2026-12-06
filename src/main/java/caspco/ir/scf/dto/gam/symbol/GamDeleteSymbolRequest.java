package caspco.ir.scf.dto.gam.symbol;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GamDeleteSymbolRequest {

    @NotBlank(message = "نماد اجباری است")
    @Size(min = 8, max = 8)
    String symbol;

    @NotBlank(message = "کد شعبه حذف کننده اجباری است")
    @Size(min = 7, max = 7)
    String branchCode;
}
