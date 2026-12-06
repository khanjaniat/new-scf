package caspco.ir.scf.dto.gam.person;

import caspco.ir.scf.dto.gam.person.type.PartyIdentifierType;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GetPersonData {

    @Schema(description = "نام و نام خانوادگی/نام")
    String name;

    @Schema(description = "نوع شخص")
    PartyIdentifierType identifierType;

    @Schema(description = "کد ملی/شناسه ملی")
    String identifierId;

    @Schema(description = "شماره شناسنامه/کد ثبت")
    String identityId;

    @Schema(description = "تاریخ تولد/تاریخ ثبت")
    String registrationDate;

    @Schema(description = "شناسه محل تولد/شناسه محل ثبت")
    Integer registrationPlace;

    @Schema(description = "کد شهاب")
    String shahabCode;

    @Schema(description = "کد معاملات بورسی")
    String bourseCode;

    @Schema(description = "کد پستی")
    String postalCode;

    @Schema(description = "کد شعبه ایجاد کننده یا آخرین ویرایش کننده")
    String branchCode;

    @Schema(description = "وضعیت شخص")
    String isActive;

//    @Schema(description = "وضعیت شخص")
//    Integer isActive;
}
