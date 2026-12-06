package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BranchLoginSendOtpRequest {

    @NotBlank(message = "نام کاربری الزامی میباشد")
    @Size(max = 100, message = "نام کاربری نامعتبر است")
    private String username;

    @NotBlank(message = "رمز عبور الزامی میباشد")
    @Size(max = 200, message = "رمز عبور نامعتبر است")
    private String password;

    @NotBlank(message = "شناسه کپچا الزامی میباشد")
    @Size(max = 256, message = "شناسه کپچا نامعتبر است")
    private String captchaId;

    @NotBlank(message = "پاسخ کپچا الزامی میباشد")
    @Pattern(regexp = "^-?\\d{1,4}$", message = "پاسخ کپچا باید عدد معتبر باشد")
    private String captchaAnswer;
}
