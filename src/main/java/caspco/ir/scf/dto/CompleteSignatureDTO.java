package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class CompleteSignatureDTO {

    @NotBlank(message = "کد ملی الزامی است")
    @Size(min = 10, max = 10, message = "کد ملی باید ۱۰ رقم باشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی باید فقط شامل ۱۰ رقم باشد")
    private String nationalCode;

    @NotBlank(message = "شماره موبایل الزامی است")
    @Size(min = 11, max = 11, message = "شماره موبایل باید ۱۱ رقم باشد")
    @Pattern(regexp = "^09\\d{9}$", message = "شماره موبایل باید با 09 شروع شود و ۱۱ رقم باشد")
    private String mobile;

    @NotBlank(message = "کد پستی الزامی است")
    @Size(min = 10, max = 10, message = "کد پستی باید ۱۰ رقم باشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد پستی باید فقط شامل ۱۰ رقم باشد")
    private String postalCode;

    @NotBlank(message = "سریال شناسه ملی الزامی است")
    @Size(max = 10, message = "سریال شناسه ملی حداکثر ۱۰ کاراکتر است")
    private String nationalCodeSerial;

    @NotBlank(message = "تاریخ تولد الزامی است")
    @Size(min = 8, max = 8, message = "تاریخ تولد باید ۸ کاراکتر باشد")
    @Pattern(regexp = "^\\d{8}$", message = "تاریخ تولد باید فقط شامل ۸ رقم باشد")
    private String birthDate;

    @NotBlank(message = "نام الزامی است")
    @Size(max = 120, message = "نام حداکثر ۱۲۰ کاراکتر است")
    private String name;

    @NotBlank(message = "نام خانوادگی الزامی است")
    @Size(max = 180, message = "نام خانوادگی حداکثر ۱۸۰ کاراکتر است")
    private String family;
}
