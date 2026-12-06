package caspco.ir.scf.dto.gam.person;

import caspco.ir.scf.dto.gam.person.type.PersonState;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class PersonData {

    @Schema(description = "نام و نام خانوادگی/نام")
    String name;

    @Schema(description = "نوع اشخاص")
    PersonState identifierType;

    @Schema(description = "کد ملی/شناسه ملی")
    String identifierId;
}
