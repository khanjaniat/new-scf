package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AccountWithdrawalPermitDocDTO {

    private BigDecimal financingCompanyDocId;
    private BigDecimal financingRequestId;
    private String docName;
    private String docBase64;
    private BigDecimal docType;
    private String contentType;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;
}
