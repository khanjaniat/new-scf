package caspco.ir.scf.service.gam.person.service;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.GamCreateSaleRequest;
import caspco.ir.scf.dto.gam.person.GamGetSaleRequest;
import caspco.ir.scf.dto.gam.person.SaleData;
import caspco.ir.scf.service.gam.person.api.GamSaleClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSaleService {

    private final GamSaleClient gamSaleClient;

    public SaleData getSale(GamGetSaleRequest request) {

//        GamBaseResponse<SaleData> gamBaseResponse = gamSaleClient.getSale(request).block();

//        if(Objects.isNull(gamBaseResponse)) {
//            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Person not found");
//        }

//        return gamBaseResponse.getData();
        return getMockData();
    }

    public SaleData createSale(GamCreateSaleRequest request) {
        GamBaseResponse<SaleData> gamBaseResponse = gamSaleClient.createSale(request).block();

        if(Objects.isNull(gamBaseResponse)) {
            throw new ResponseStatusException(HttpStatus.NOT_ACCEPTABLE, "Sale not created");
        }

        return gamBaseResponse.getData();
    }

    public static SaleData getMockData() {
        return SaleData.builder().identifierId("0067890123").value(new BigDecimal(920000000)).branchCode("2012").build();
    }
}
