package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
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
public class FinancingRequestContractSignRequest {


    private static final int MAX_PDF_BASE64_CHARS = 21_000_000;

    @NotNull(message = "شناسه درخواست تامین مالی الزامی میباشد")
    @Positive(message = "شناسه درخواست تامین مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;

    @NotBlank(message = "فایل PDF امضاشده به صورت Base64 الزامی میباشد")
    @Size(min = 1, max = MAX_PDF_BASE64_CHARS, message = "حجم رشته Base64 فایل بیش از حد مجاز است")
    private String pdfSignBase64Doc;

    @NotNull(message = "شناسه امضا الزامی میباشد")
    @Positive(message = "شناسه امضا باید بزرگتر از صفر باشد")
    private BigDecimal signatureId;

    private boolean signComplete;
}
