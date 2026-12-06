package caspco.ir.scf.model;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "SCF_PARAM")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ScfParam {
    @Id
    @Column(name = "SCF_PARAM_ID")
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "scf_param_seq")
    @SequenceGenerator(name = "scf_param_seq", sequenceName = "SCF_PARAM_SEQ", allocationSize = 1)
    private Long id;

    @Column(name = "SCF_PARAM_NAME", length = 120)
    private String name;

    @Column(name = "VALUE", length = 512)
    private String value;

    @Column(name = "IS_ENABLE")
    private Integer isEnable;

    @Column(name = "SCF_PARAM_DESCRIPTION", length = 500)
    private String description;




}
