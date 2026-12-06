package caspco.ir.scf.service.gam.symbol.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.GamCreateSymbolRequest;
import caspco.ir.scf.dto.gam.symbol.SymbolData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.model.gam.ECredit;
import caspco.ir.scf.model.gam.ESymbol;
import caspco.ir.scf.repository.gam.SymbolRepository;
import caspco.ir.scf.service.gam.product.service.GamCreditLimitComponent;
import caspco.ir.scf.service.gam.symbol.api.GamSymbolClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSymbolCreationService {

    private final GamSymbolClient gamSymbolClient;
    private final SymbolRecordManager symbolRecordManager;
    private final SymbolRepository symbolRepository;
    private final GamCreditLimitComponent gamCreditLimitComponent;

    @Transactional
    public Long createSymbol(GamCreateSymbolRequest request) {

        symbolRepository.lockTableExclusive();

        BigDecimal usedSecuritiesCount = symbolRepository.sumAllUsedSecurities(SymbolType.fromValue(request.getSymbolType()));

        ECredit eCredit = gamCreditLimitComponent.getCredit(SymbolType.fromValue(request.getSymbolType()));;

        final BigDecimal REMAINED_COUNT = eCredit.getCreditLimit().subtract(usedSecuritiesCount);

        if (REMAINED_COUNT.compareTo(request.getSecuritiesCount()) < 0) {
            throw new RuntimeException("Remaining count is less than total securities count");
        }

        ESymbol eSymbol = symbolRecordManager.createRecord(request,eCredit);

//        try {
//            GamBaseResponse<SymbolData> gamBaseResponse = gamSymbolClient.createSymbol(request).block();
            GamBaseResponse<SymbolData> gamBaseResponse = GamBaseResponse.<SymbolData>builder().errorCode(200).errorDescription("OK").data(getMockData()).build();
//        } catch (Exception ex) {
//            log.error(ex.getMessage);
//        }

//        if(Objects.isNull(gamBaseResponse)) {
//            throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
//        }

        symbolRecordManager.markCreated(eSymbol, gamBaseResponse);

        return eSymbol.getSymbolId();
    }

    private static void validateRequest() {

    }

    public static SymbolData getMockData() {
        return SymbolData.builder().branchCode("1900112").maturityDate("1405/02/31").securitiesCount(BigDecimal.valueOf(9876)).symbol("ذگ03402").type(1).build();
    }
}
