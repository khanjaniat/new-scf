package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserOwnRegistrationDataDTO {
    private CompanyListItemDTO company;
    private List<CompanyAccountsDTO> companyAccounts;
    private List<CompanySignatureResponseDTO> companySignatures;
    private List<CompanyDocumentDTO> companyDocuments;
    private List<BranchUserCreatedResponseDTO> companyUsers;
    private boolean isSignature;
}
