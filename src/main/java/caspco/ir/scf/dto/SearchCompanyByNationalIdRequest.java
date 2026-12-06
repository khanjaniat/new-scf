package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchCompanyByNationalIdRequest {

    @NotBlank(message = "شناسه ملی الزامی میباشد")
    @Pattern(regexp = "^\\d{10,11}$",
            message = "شناسه ملی شرکت (11 رقم) یا حقیقی (10 رقم) باید به‌صورت عددی وارد شود")
    private String nationalId;
}
