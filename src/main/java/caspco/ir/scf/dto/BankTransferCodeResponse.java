package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanyAccounts;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.User;
import caspco.ir.scf.util.OracleDateConverter;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Optional;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class BankTransferCodeResponse {


    @JsonProperty("dateTime")
    private String dateTime;


    @JsonProperty("retCode")
    private String retCode;


    @JsonProperty("retDesc")
    private String retDesc;


    @JsonProperty("httpStatus")
    private String httpStatus;

    @JsonProperty("baratTransferId")
    private String baratTransferId;



}

