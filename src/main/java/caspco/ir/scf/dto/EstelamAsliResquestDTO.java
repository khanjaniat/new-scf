package caspco.ir.scf.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class EstelamAsliResquestDTO {
    private int estlmId;
    private int cstmrType;
    private Long cstmrShenase;
    private String cstmrName;
    private String cstmrLName;
    private boolean customerIsForeign;
}
