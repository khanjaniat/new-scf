package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CivilRegistryInquiryRequest {


    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی 10 رقم می باشد")
    private String nationalCode;

    @NotBlank(message = "تاریخ تولد الزامی میباشد")
    @Pattern(regexp = "^\\d{8}$",
            message = "تاریخ تولد 8 رقم می باشد")
    private String birthDate;

}

