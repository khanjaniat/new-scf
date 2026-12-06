package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InsertSettelmentRequestDTO {

    @NotNull(message = "شناسه درخواست مالی الزامی است")
    private BigDecimal financingRequestsId;

    @NotNull(message = "مبلغ کارمزد الزامی است")
    private BigDecimal feeAmount;

    @NotNull(message = "مبلغ خالص الزامی است")
    private BigDecimal netAmount;

    @NotBlank(message = "شماره سند کر الزامی است")
    private String coreReferenceNo;

    @NotNull(message = "تاریخ کر الزامی است")
    @Pattern(regexp = "^\\d{4}/\\d{2}/\\d{2}$", message = "فرمت تاریخ کر باید YYYY/MM/DD باشد (شمسی)")
    private String coreDate;
}
