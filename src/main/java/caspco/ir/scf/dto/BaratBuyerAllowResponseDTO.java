package caspco.ir.scf.dto;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BaratBuyerAllowResponseDTO {
    private int creditTypeId;
    private String name;
    private int sellerAllow;
    private int buyerAllow;
    private String ename;
    private int status;
    private int parentId;
    private BigDecimal minAmount;
    private BigDecimal maxAmount;
}
