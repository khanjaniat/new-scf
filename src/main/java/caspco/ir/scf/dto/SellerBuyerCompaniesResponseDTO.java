package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SellerBuyerCompaniesResponseDTO {
    private CompanyFullDTO sellerCompany;
    private CompanyFullDTO buyerCompany;
}
