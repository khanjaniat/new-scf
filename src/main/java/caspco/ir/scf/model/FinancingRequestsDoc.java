package caspco.ir.scf.model;


import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FINANCING_REQUESTS_DOC")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingRequestsDoc {

    @Id
    @Column(name = "FINANCING_REQUESTS_DOC_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_requests_doc_seq")
    @SequenceGenerator(name = "financing_requests_doc_seq", sequenceName = "FINANCING_REQUESTS_DOC_SEQ", allocationSize = 1)
    private BigDecimal financingRequestsDocId;

    @Column(name = "FINANCING_REQUESTS_ID")
    private BigDecimal financingRequestsId;

    @Column(name = "COMPANY_SIGNATURE_CONDITION_ID")
    private BigDecimal companySignatureConditionId;



    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;


    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;


    @Lob
    @Column(name = "DOC")
    private String doc;


    @Lob
    @Column(name = "SIGN_DOC")
    private String signDoc;

    @Lob
    @Column(name = "FINAL_DOC")
    private String finalDoc;


    @Lob
    @Column(name = "DSS_SIGN_DOC")
    private String dssSignDoc;


    @Column(name = "ISENABLE")
    private BigDecimal isEnable;

    @Column(name = "SIGN_ISCOMPLETE")
    private BigDecimal signIsComplete;




    @Column(name = "REQUEST_ID", length = 20)
    private String requestId;


    @Column(name = "DRAFT_ID", length = 20)
    private String draftId;

    @Column(name = "STATE", length = 20)
    private String state;


    @Column(name = "ENDORSEMENT_SERIAL_NUMBER")
    private String endorsementSerialNumber;

}
