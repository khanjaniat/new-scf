package caspco.ir.scf.dto.system;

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
public class DiscountInquiryRequest {


    @NotBlank(message = "baratDiscountCode is required")
    private String baratDiscountCode;

//    private String cif;


}
