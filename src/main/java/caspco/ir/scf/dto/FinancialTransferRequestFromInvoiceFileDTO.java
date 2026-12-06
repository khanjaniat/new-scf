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
public class FinancialTransferRequestFromInvoiceFileDTO {

    private static final int MAX_ACCOUNT_WITHDRAWAL_PERMIT_BASE64_CHARS = 21_000_000;

    @NotNull(message = "شناسه درخواست مالی اصلی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی اصلی باید بزرگتر از صفر باشد")
    private BigDecimal parentFinancingRequestsId;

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


    @NotBlank(message = "نام سفارش الزامی است")
    @Size(max = 200, message = "نام نام سفارش  حداکثر ۲۰۰ کاراکتر است")
    private String orderName;
//
//    @NotBlank(message = "مجوز برداشت از حساب به صورت  الزامی است")
//    @Size(min = 1, max = MAX_ACCOUNT_WITHDRAWAL_PERMIT_BASE64_CHARS, message = "حجم رشته  مجوز برداشت از حساب بیش از حد مجاز است")
//    private String accountWithdrawalPermitBase64;

}
