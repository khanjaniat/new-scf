package caspco.ir.scf.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FinancialRequestDiscountDTO {

    @NotNull(message = "شناسه درخواست مالی اصلی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی اصلی  باید بزرگتر از صفر باشد")
    private BigDecimal parentFinancingRequestsId;

    @Min(value = 1, message = "شناسه شعبه تامین کننده باید بزرگتر از صفر باشد")
    private int providerBranchId;

    @NotNull(message = "مبلغ تنزیل الزامی است")
    @DecimalMin(value = "10000", message = "مبلغ تنزیل نمی‌تواند کمتر از 10000 باشد")
    private BigDecimal discountAmount;


}

