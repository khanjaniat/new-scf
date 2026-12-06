package caspco.ir.scf.dto.gam.person;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GamGetSaleRequest {

    @NotBlank(message = "کد ملی/شناسه ملی اجباری است")
    @Size(min = 10, max = 11)
    String identifierId;
}
