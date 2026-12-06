package caspco.ir.scf.dto.gam.person;


import caspco.ir.scf.dto.gam.person.type.PartyIdentifierType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GamRegisterPersonRequest {

    @NotBlank(message = "نام و نام خانوادگی/نام اجباری است")
    @Size(min = 1, max = 50)
    String name;

    @NotNull(message = "نوع شخص اجباری است (این فیلد قابل تغییر نمی باشد)")
    @Size(min = 1, max = 1)
    PartyIdentifierType identifierType;

    @NotBlank(message = "کد ملی/شناسه ملی اجباری است (این فیلد قابل تغییر نمی باشد)")
    @Size(min = 10, max = 11)
    String identifierId;

    @NotBlank(message = "شماره شناسنامه/کد ثبت اجباری است")
    @Size(min = 10, max = 11)
    String identityId;

    @Schema(description = "تاریخ تولد/تاریخ ثبت اجباری نیست")
    @Size(min = 8, max = 8)
    String registrationDate;

    @Schema(description = "شناسه محل تولد/شناسه محل ثبت اجباری نیست")
    @Size(max = 5)
    Integer registrationPlace;

    @Schema(description = "کد شهاب اجباری نیست")
    @Size(max = 16)
    String shahabCode;

    @Schema(description = "کد معاملات بورسی اجباری نیست")
    @Size(max = 8)
    String bourseCode;

    @Schema(description = "کد پستی اجباری نیست")
    @Size(max = 10)
    String postalCode;

    @NotBlank(message = "کد شعبه ویرایش کننده اجباری است")
    @Size(min = 7, max = 7)
    String branchCode;
}
