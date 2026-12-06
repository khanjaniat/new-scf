package caspco.ir.scf.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.ToString;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "SCF_PROGRAMS")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScfPrograms {

    @Id
    @Column(name = "SCF_PROGRAMS_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "scf_programs_seq")
    @SequenceGenerator(name = "scf_programs_seq", sequenceName = "SCF_PROGRAMS_SEQ", allocationSize = 1)
    private BigDecimal scfProgramsId;

    @Column(name = "PROGRAM_CODE", length = 100)
    private String programCode;

    @OneToMany(mappedBy = "scfProgram", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    @JsonIgnore
    private List<CreditRequest> creditRequests;

    @OneToMany(mappedBy = "scfProgram", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @ToString.Exclude
    @JsonIgnore
    private List<CreditAccounts> creditAccounts;


    @Column(name = "COMPANY_ID", insertable = false, updatable = false)
    private BigDecimal companyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "COMPANY_ID", referencedColumnName = "COMPANY_ID")
    @ToString.Exclude
    @JsonIgnore
    private Company company;

    @Column(name = "TOTAL_LIMIT", precision = 20, scale = 2)
    private BigDecimal totalLimit;

    @Column(name = "UTILIZED_AMOUNT", precision = 20, scale = 2)
    private BigDecimal utilizedAmount;





    @Column(name = "AVAILABLE_AMOUNT")
    private BigDecimal availableAmount;


    @Column(name = "STATUS")
    private BigDecimal status;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

//    @PrePersist
//    protected void onPrePersist() {
//        // Set temporary program code to satisfy NOT NULL constraint
//        // Will be updated in PostPersist with actual ID
//        if (programCode == null || programCode.isEmpty()) {
//            this.programCode = "TEMP-" + System.currentTimeMillis();
//        }
//    }

    @PostPersist
    protected void onPostPersist() {
        // Generate program code after ID is assigned
        if (scfProgramsId != null) {
            String paddedId = String.format("%010d", scfProgramsId.longValue());
            this.programCode = "SCF-" + paddedId;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

