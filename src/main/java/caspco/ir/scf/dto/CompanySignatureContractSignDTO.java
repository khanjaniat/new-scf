package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mirrors {@link caspco.ir.scf.model.CompanySignature} columns relevant to contract signing,
 * plus {@code signed} / {@code docSignDate} from {@code FINANCING_REQUESTS_DOC_SIGN}.
 * The same {@code nationalCode} may appear in several {@link ContractSignConditionGroupDTO} groups
 * when that person has multiple rows (different {@code companySignatureId}) under different {@code conditionId}.
 */
@Data
@Builder(toBuilder = true)
@NoArgsConstructor
@AllArgsConstructor
public class CompanySignatureContractSignDTO {

    private BigDecimal companySignatureId;
    private BigDecimal companyId;
    private BigDecimal conditionId;
    private BigDecimal cif;
    private String nationalCode;
    private String clientName;
    private BigDecimal status;
    private BigDecimal place;
    private BigDecimal signNeedNo;
    private BigDecimal stamp;
    private String mobile;
    private String postalcode;
    private String nationalCodeSerial;
    private String birthDate;
    private String name;
    private String family;
    private Integer iscomplete;
    private Integer isStartSign;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime createDate;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime modifyDate;

    private boolean signed;

    @JsonFormat(pattern = "yyyy-MM-dd'T'HH:mm:ss")
    private LocalDateTime docSignDate;


    private int signedSignatureRowCount;


    private boolean isFirst;
}
