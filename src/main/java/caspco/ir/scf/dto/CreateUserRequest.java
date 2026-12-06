package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateUserRequest {


    @NotBlank(message = "شماره موبایل الزامی است")
    @Size(max = 20, message = "شماره موبایل حداکثر ۲۰ کاراکتر باشد")
    private String mobile;

    @NotBlank(message = "کد ملی کاربر الزامی است")
    @Size(min = 10, max = 10, message = "کد ملی باید ۱۰ رقم باشد")
    private String nationalCode;

    @NotBlank(message = "تاریخ تولد الزامی میباشد")
    @Pattern(regexp = "^\\d{8}$",
            message = "تاریخ تولد 8 رقم می باشد")
    private String birthDate;

    private boolean isSignature;

}
