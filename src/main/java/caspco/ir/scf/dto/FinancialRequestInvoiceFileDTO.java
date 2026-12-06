package caspco.ir.scf.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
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
public class FinancialRequestInvoiceFileDTO {

    @NotNull(message = "شناسه حساب اعتباری الزامی است")
    @DecimalMin(value = "1", message = "شناسه حساب اعتباری باید بزرگتر از صفر باشد")
    private BigDecimal creditAccountsId;

    @NotNull(message = "شناسه شرکت فروشنده الزامی است")
    @DecimalMin(value = "1", message = "شناسه شرکت فروشنده باید بزرگتر از صفر باشد")
    private BigDecimal sellerCompanyId;

    @Min(value = 1, message = "شناسه شعبه تامین کننده باید بزرگتر از صفر باشد")
    private int providerBranchId;

    @NotNull(message = "مبلغ اعتبار مورد نیاز الزامی است")
    @DecimalMin(value = "1", message = "مبلغ اعتبار مورد نیاز کمتر از 1 باشد")
    private BigDecimal invoiceRequestAmount;

    @NotBlank(message = "تاریخ سررسید الزامی است")
    @Pattern(regexp = "^\\d{4}/\\d{2}/\\d{2}$", message = "فرمت تاریخ سررسید باید YYYY/MM/DD باشد (شمسی)")
    private String requestedDueDate;

    @NotBlank(message = "نام سفارش الزامی است")
    @Size(max = 200, message = "نام نام سفارش  حداکثر ۲۰۰ کاراکتر است")
    private String orderName;
}
