package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "PROVINCE")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Province {

    @Id
    @Column(name = "PROVINCE_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "province_seq")
    @SequenceGenerator(name = "province_seq", sequenceName = "PROVINCE_SEQ", allocationSize = 1)
    private BigDecimal provinceId;

    @Column(name = "PROVINCE_CODE", length = 255)
    private String provinceCode;

    @Column(name = "PROVINCE_NAME", length = 255)
    private String provinceName;

    @Column(name = "IS_ENABLE", precision = 1, scale = 0)
    private BigDecimal isEnable;

    @Column(name = "CREATE_DATE")
    private LocalDateTime createDate;

    @Column(name = "MODIFY_DATE")
    private LocalDateTime modifyDate;

    @PrePersist
    protected void onCreate() {
        if (createDate == null) {
            createDate = LocalDateTime.now();
        }
        if (isEnable == null) {
            isEnable = BigDecimal.ONE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        modifyDate = LocalDateTime.now();
    }
}

