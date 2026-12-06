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
public class BranchLoginVerifyOtpRequest {

    @NotBlank(message = "نام کاربری الزامی میباشد")
    @Size(max = 100, message = "نام کاربری نامعتبر است")
    private String username;

    @NotBlank(message = "رمز یکبار مصرف الزامی میباشد")
    @Pattern(regexp = "^\\d{5}$", message = "رمز یکبار مصرف باید 5 رقم باشد")
    private String otp;

    @NotBlank(message = "کلید رمز یکبار مصرف الزامی میباشد")
    @Size(max = 120, message = "کلید رمز یکبار مصرف نامعتبر است")
    private String challengeKey;


    @Positive(message = "شناسه کاربر باید عدد مثبت باشد")
    private BigDecimal userId;
}
