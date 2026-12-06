package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class ValidateRegistrationOtpRequest {

    @NotBlank(message = "شماره موبایل الزامی میباشد")
    @Pattern(regexp = "^09\\d{9}$", message = "شماره موبایل با 09 باید شروع شود")
    private String mobile;


    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی 10 رقم می باشد")
    private String nationalCode;

    @NotBlank(message = "کلید رمز یکبار مصرف الزامی میباشد")
    private String challengeKey;

    @NotBlank(message = "رمز یکبار مصرف الزامی میباشد")
    @Pattern(regexp = "^\\d{5}$", message = "رمز یکبار مصرف 5 رقم می باشد")
    private String otp;

    private CompanyType companyType;

    @NotBlank(message = "شتاسه ملی شرکت یا کد ملی فرد الزامی میباشد")
    @Pattern(regexp = "^\\d{10,11}$",
            message = "شتاسه ملی شرکت و حقوقی 11  یا کد ملی فرد و حقیقی 10 رقم می باشد")
    private String nationalId;



    @NotBlank(message = "شناسه کپچا الزامی هست")
    private String captchaId;

    @NotBlank(message = "پاسخ کپچا الزامی هست")
    private String captchaAnswer;


}

