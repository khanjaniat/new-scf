package caspco.ir.scf.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "FINANCING_REQUESTS_STATUS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FinancingRequestsStatus {

    @Id
    @Column(name = "FINANCING_REQUESTS_STATUS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "financing_requests_status_seq")
    @SequenceGenerator(
            name = "financing_requests_status_seq",
            sequenceName = "FINANCING_REQUESTS_STATUS_SEQ",
            allocationSize = 1
    )
    private BigDecimal financingRequestsStatusId;

    @Column(name = "FINANCING_REQUESTS_STATUS_NAME", length = 120)
    private String financingRequestsStatusName;

    @Column(name = "FINANCING_REQUESTS_STATUS_ENAME", length = 120)
    private String financingRequestsStatusEname;
}

