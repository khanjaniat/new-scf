package caspco.ir.scf.model;


import caspco.ir.scf.dto.CompanyType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CancelBaratDto {

    private FinancingRequests financingRequest;
    private String requestId;
    private String nationalId;
    private CompanyType companyType;
    private String branchCode;
}
