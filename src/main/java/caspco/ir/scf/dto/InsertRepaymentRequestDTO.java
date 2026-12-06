package caspco.ir.scf.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsertRepaymentRequestDTO {

    @NotNull(message = "شناسه درخواست مالی الزامی است")
    private BigDecimal financingRequestsId;

    @NotNull(message = "کل بدهی الزامی است")
    private BigDecimal totalDueAmount;

    @NotNull(message = "مبلغ سود الزامی است")
    private BigDecimal interestAmount;

    @NotNull(message = "جریمه تأخیر الزامی است")
    private BigDecimal penaltyAmount;

    @NotNull(message = "مبلغ پرداخت‌شده الزامی است")
    private BigDecimal paidAmount;

    @NotNull(message = "مانده بدهی الزامی است")
    private BigDecimal remainingAmount;

    @NotNull(message = "تاریخ پرداخت الزامی است")
    @Pattern(regexp = "^\\d{4}/\\d{2}/\\d{2}$", message = "فرمت تاریخ پرداخت باید YYYY/MM/DD باشد (شمسی)")
    private String paidDate;

    @NotBlank(message = "شماره سند هسته الزامی است")
    private String coreReferenceNo;

    @NotNull(message = "وضعیت الزامی است")
    @Min(value = 0, message = "وضعیت باید 0 یا 1 باشد")
    @Max(value = 1, message = "وضعیت باید 0 یا 1 باشد")
    private BigDecimal status;
}
