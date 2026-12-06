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
public class FinancialRequestTransferDTO {
    private static final int MAX_ACCOUNT_WITHDRAWAL_PERMIT_BASE64_CHARS = 21_000_000;

    @NotNull(message = "شناسه درخواست مالی اصلی الزامی است")
    @DecimalMin(value = "1", message = "شناسه درخواست مالی اصلی  باید بزرگتر از صفر باشد")
    private BigDecimal parentFinancingRequestsId;


    @NotNull(message = "شناسه شرکت فروشنده الزامی است")
    @DecimalMin(value = "1", message = "شناسه شرکت فروشنده باید بزرگتر از صفر باشد")
    private BigDecimal sellerCompanyId;

    @Min(value = 1, message = "شناسه شعبه تامین کننده باید بزرگتر از صفر باشد")
    private int providerBranchId;

    @NotNull(message = "مبلغ فاکتور الزامی است")
    @DecimalMin(value = "10000", message = "مبلغ فاکتور نمی‌تواند کمتر از 10000 باشد")
    private BigDecimal invoiceTotalAmount;


    @NotNull(message = "مبلغ اعتبار مورد نیاز الزامی است")
    @DecimalMin(value = "1", message = "مبلغ اعتبار مورد نیاز کمتر از 1 باشد")
    private BigDecimal invoiceRequestAmount;

    @NotBlank(message = "نام سفارش الزامی است")
    @Size(max = 200, message = "نام نام سفارش  حداکثر ۲۰۰ کاراکتر است")
    private String orderName;

    @NotBlank(message = "مجوز برداشت از حساب به صورت  الزامی است")
    @Size(min = 1, max = MAX_ACCOUNT_WITHDRAWAL_PERMIT_BASE64_CHARS, message = "حجم رشته  مجوز برداشت از حساب بیش از حد مجاز است")
    private String accountWithdrawalPermitBase64;


    // List of invoice items
    @NotEmpty(message = "لیست فاکتورها نمی‌تواند خالی باشد")
    @Valid
    private List<InvoiceItem> invoices;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class InvoiceItem {
        @NotBlank(message = "شماره فاکتور الزامی است")
        private String invoiceNo;


        @NotBlank(message = "تاریخ فاکتور الزامی است")
        @Pattern(regexp = "^\\d{4}/\\d{2}/\\d{2}$", message = "فرمت تاریخ فاکتور باید YYYY/MM/DD باشد")
        private String invoiceDate;

        @NotNull(message = "مبلغ فاکتور الزامی است")
        @DecimalMin(value = "10000", message = "مبلغ فاکتور نمی‌تواند کمتر از 10000 باشد")
        private BigDecimal invoiceAmount;


        @NotBlank(message = "شناسه مالیاتی الزامی است")
        @Pattern(
                regexp = "^[A-Za-z0-9]{6}[0-9]{16}$",
                message = "شناسه مالیاتی باید دقیقاً 22 کاراکتر باشد؛ ۶ کاراکتر اول حرف یا عدد انگلیسی و ۱۶ کاراکتر بعدی فقط عدد")
        private String taxId;
    }

}

