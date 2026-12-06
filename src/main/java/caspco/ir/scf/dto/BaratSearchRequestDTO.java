package caspco.ir.scf.dto;


import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Builder
@Data
@AllArgsConstructor
@NoArgsConstructor
public class BaratSearchRequestDTO {
    @Min(value = 0, message = "شماره صفحه باید 0 یا بیشتر باشد")
    @Builder.Default
    private int page = 0;


    @Min(value = 10, message = "اندازه باید 10 یا بیشتر باشد")
    @Builder.Default
    private int size = 10;


    private BigDecimal status;

    private String buyerNationalId;
    private String sellerNationalId;
    private String buyerCompanyName;
    private String sellerCompanyName;
    private String startDate;
    private String endDate;
}
