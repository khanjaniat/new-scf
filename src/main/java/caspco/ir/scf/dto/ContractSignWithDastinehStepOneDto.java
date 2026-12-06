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
public class ContractSignWithDastinehStepOneDto {


    private static final int MAX_CERTIFICATE_CHARS = 500_000;

    @NotNull(message = "شناسه درخواست تامین مالی الزامی میباشد")
    @Positive(message = "شناسه درخواست تامین مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;

    @NotBlank(message = "گواهی امضا الزامی میباشد")
    @Size(min = 1, max = MAX_CERTIFICATE_CHARS, message = "طول گواهی امضا بیش از حد مجاز است")
    private String certificate;

    @NotNull(message = "شناسه امضا الزامی میباشد")
    @Positive(message = "شناسه امضا باید بزرگتر از صفر باشد")
    private BigDecimal signatureId;
}
