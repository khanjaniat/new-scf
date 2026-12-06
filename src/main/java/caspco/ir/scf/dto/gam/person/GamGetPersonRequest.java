package caspco.ir.scf.dto.gam.person;

import caspco.ir.scf.dto.gam.person.type.PartyIdentifierType;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;


@Value
@Builder
@Jacksonized
public class GamGetPersonRequest {

    @NotBlank(message = "کد ملی/شناسه ملی اجباری است")
    @Size(min = 10, max = 11)
    String identifierId;

    @NotNull(message = "نوع شخص اجباری است")
    PartyIdentifierType identifierType;
}
