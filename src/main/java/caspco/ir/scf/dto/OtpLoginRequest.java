package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OtpLoginRequest {

    @NotBlank(message = "شماره موبایل الزامی میباشد")
    @Pattern(regexp = "^09\\d{9}$", message = "شماره موبایل باید با 09 شروع شود و 11 رقم باشد")
    private String mobile;

    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی باید 10 رقم باشد")
    private String nationalCode;

    @NotBlank(message = "رمز یکبار مصرف الزامی میباشد")
    @Pattern(regexp = "^\\d{5}$", message = "رمز یکبار مصرف باید 5 رقم باشد")
    private String otp;


    @Positive(message = "شناسه کاربر باید عدد مثبت باشد")
    private BigDecimal userId;

    @NotBlank(message = "کلید رمز یکبار مصرف الزامی میباشد")
    @Size(max = 120, message = "کلید رمز یکبار مصرف نامعتبر است")
    private String challengeKey;
}
