package caspco.ir.scf.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "CITY")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class City {

    @Id
    @Column(name = "CITY_ID")
    private BigDecimal cityId;

//    @Column(name = "PROVINCE_ID", insertable = false, updatable = false)
//    private BigDecimal provinceId;
//
//    @ManyToOne(fetch = FetchType.LAZY)
//    @JoinColumn(name = "PROVINCE_ID", referencedColumnName = "PROVINCE_ID")
//    private Province province;
//
//    @Column(name = "CITY_CODE", length = 255)
//    private String cityCode;

    @Column(name = "CITY_NAME", length = 255)
    private String cityName;

    @Column(name = "IS_ENABLE", precision = 1, scale = 0)
    private BigDecimal isEnable;

//    @Column(name = "CREATE_DATE")
//    private LocalDateTime createDate;
//
//    @Column(name = "MODIFY_DATE")
//    private LocalDateTime modifyDate;

//    @PrePersist
//    protected void onCreate() {
//        if (createDate == null) {
//            createDate = LocalDateTime.now();
//        }
//        if (isEnable == null) {
//            isEnable = BigDecimal.ONE;
//        }
//    }

//    @PreUpdate
//    protected void onUpdate() {
//        modifyDate = LocalDateTime.now();
//    }
}

