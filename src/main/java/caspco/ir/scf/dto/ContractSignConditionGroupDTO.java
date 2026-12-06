package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * Signers required for one {@code COMPANY_SIGNATURE.CONDITION_ID} on this financing request,
 * resolved from the latest enabled {@link caspco.ir.scf.model.FinancingRequestsDoc} for that condition.
 * The same person ({@code nationalCode}) may appear in several groups if they have multiple
 * {@link caspco.ir.scf.model.CompanySignature} rows under different conditions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContractSignConditionGroupDTO {

    private BigDecimal conditionId;


    private BigDecimal financingRequestsDocId;

    private List<CompanySignatureContractSignDTO> signers;
}
