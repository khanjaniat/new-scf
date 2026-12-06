package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CompanyDocumentDTO {
    private BigDecimal companyDocumentsId;
    private BigDecimal companyId;
    private BigDecimal companyDocumentsType;
    private String documentBase64;  // Base64 encoded if needed for single fetch; null in list
    private BigDecimal status;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;
    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime modifyDate;
}
