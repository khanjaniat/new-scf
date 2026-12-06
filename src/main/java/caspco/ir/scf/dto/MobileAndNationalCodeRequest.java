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
public class MobileAndNationalCodeRequest {

    @NotBlank(message = "شماره موبایل الزامی میباشد")
    @Pattern(regexp = "^09\\d{9}$", message = "شماره موبایل باید با 09 شروع شود و 11 رقم باشد")
    private String mobile;

    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی باید 10 رقم باشد")
    private String nationalCode;

    @NotBlank(message = "شناسه کپچا الزامی میباشد")
    @Size(max = 256, message = "شناسه کپچا نامعتبر است")
    private String captchaId;

    @NotBlank(message = "پاسخ کپچا الزامی میباشد")
    @Pattern(regexp = "^-?\\d{1,4}$", message = "پاسخ کپچا باید عدد معتبر باشد")
    private String captchaAnswer;
}
