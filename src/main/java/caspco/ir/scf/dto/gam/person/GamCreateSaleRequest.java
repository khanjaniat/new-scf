package caspco.ir.scf.dto.gam.person;


import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

import java.math.BigDecimal;

@Value
@Builder
@Jacksonized
public class GamCreateSaleRequest {

    @NotBlank(message = "کد ملی/شناسه ملی اجباری است")
    @Size(min = 11, max = 11)
    String identifierId;

    @DecimalMin(value = "0", inclusive = false, message = "عدد باید حداقل یک رقمی باشد")
    @Digits(integer = 15, fraction = 0, message = "طول عدد حداکثر باید 15 رقم باشد")
    BigDecimal value;

    @NotBlank(message = "کد شعبه ایجاد کننده اجباری است")
    @Size(min = 7, max = 7)
    String branchCode;
}
