package caspco.ir.scf.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractSignWithDigiSign {

    @NotNull(message = "شناسه درخواست مالی الزامی است")
    @DecimalMin(value = "1", message = "شناسهدرخواست مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;

    @NotBlank(message = "کد ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10}$", message = "کد ملی 10 رقم می باشد")
    private String signatureNationalCode;

    @NotBlank(message = "شماره موبایل الزامی است")
    @Size(min = 11, max = 11, message = "شماره موبایل باید ۱۱ رقم باشد")
    @Pattern(regexp = "^09\\d{9}$", message = "شماره موبایل باید با 09 شروع شود و ۱۱ رقم باشد")
    private String signatureMobileNumber;


    @NotBlank(message = "پسورد الزامی میباشد")
    @Size(min = 5, max = 30, message = "طول پسورد بیش از حد مجاز است")
    private String digiSignPassword;



}
