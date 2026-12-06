package caspco.ir.scf.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "FEE_PAY")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeePay {


    @Id
    @Column(name = "FEE_PAY_ID")
    private BigDecimal feePayId;

    @Column(name = "FINANCING_REQUESTS_ID", insertable = false, updatable = false)
    private BigDecimal financingRequestsId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "FINANCING_REQUESTS_ID", referencedColumnName = "FINANCING_REQUESTS_ID")
    @JsonIgnore
    private FinancingRequests financingRequests;

    @Column(name = "AMOUNT", precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "RRN", length = 12)
    private Long rrn;

    @Column(name = "TRACE", length = 6)
    private Long trace;



    @Column(name = "TRACKING_CODE", length = 120)
    private String trackingCode;

    @Column(name = "GOV_ID", length = 30)
    private String govId;

    @Column(name = "TXN_DATE")
    private LocalDateTime txnDate;

    @Column(name = "CONFIRM_DATE")
    private LocalDateTime confirmDate;

    @Column(name = "STATE", length = 20)
    private String state;

    @Column(name = "REQUESTID", length = 20)
    private String requestId;




}
