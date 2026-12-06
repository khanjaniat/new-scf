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
public class ProviderBranchRequestDTO {
    
    @NotBlank(message = "کد شعبه الزامی است")
    @Size(max = 6, message = "کد شعبه نمی‌تواند بیشتر از 6 کاراکتر باشد")
    private String branchCode;
    
    @NotBlank(message = "نام شعبه الزامی است")
    @Size(max = 250, message = "نام شعبه نمی‌تواند بیشتر از 250 کاراکتر باشد")
    private String branchName;
    
    @Size(max = 20, message = "کد SWIFT نمی‌تواند بیشتر از 20 کاراکتر باشد")
    private String branchSwiftCode;
    
    @Size(max = 1024, message = "آدرس نمی‌تواند بیشتر از 1024 کاراکتر باشد")
    private String address;
    
    @Pattern(regexp = "^\\d{10}$", message = "کد پستی باید 10 رقم باشد")
    private String postalCode;
}

