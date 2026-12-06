package caspco.ir.scf.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCING_REQUESTS_DOC_SIGN")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingRequestsDocSign {

    @Id
    @Column(name = "FINANCING_REQUESTS_DOC_SIGN_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_requests_doc_sign_seq")
    @SequenceGenerator(name = "financing_requests_doc_sign_seq", sequenceName = "FINANCING_REQUESTS_DOC_SIGN_SEQ", allocationSize = 1)
    private BigDecimal financingRrequestsDocSignId;

    @Column(name = "FINANCING_REQUESTS_SIGN_ID")
    private BigDecimal financingRequestsSignId;

    @Column(name = "SIGNATURE_ID")
    private BigDecimal signatureId;


    @Column(name = "SIGN_DATE")
    private LocalDateTime signDate;

    @Column(name = "FILE_NAME")
    private String fileName;


    @Column(name = "FILE_SIZE")
    private int fileSize;

    @Lob
    @Column(name = "SIGN_FILE")
    private String signFile;


    @Column(name = "ISENABLE")
    private BigDecimal isEnable;

    @Column(name = "SIGNER_NATIONAL_CODE")
    private String signerNationalCode;
}
