package caspco.ir.scf.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProviderBranchResponseDTO {
    private int providerBranchId;
    private String branchCode;
    private String branchName;
    private String branchSwiftCode;
    private String address;
    private String postalCode;
}

