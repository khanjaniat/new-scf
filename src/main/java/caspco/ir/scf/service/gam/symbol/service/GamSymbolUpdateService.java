package caspco.ir.scf.service.gam.symbol.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.GamUpdateSymbolRequest;
import caspco.ir.scf.dto.gam.symbol.SymbolData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.exception.BaseException;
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
import java.util.Objects;

import static caspco.ir.scf.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSymbolUpdateService {

    private final GamSymbolClient gamSymbolClient;
    private final SymbolRecordManager symbolRecordManager;
    private final SymbolRepository symbolRepository;
    private final GamCreditLimitComponent gamCreditLimitComponent;

    @Transactional
    public boolean updateSymbol(Long symbolId, GamUpdateSymbolRequest request) {

        symbolRepository.lockTableExclusive();

        ESymbol eSymbol = symbolRepository.findById(symbolId).orElseThrow(() -> new BaseException(SYMBOL_NOT_FOUND.getMessage(), SYMBOL_NOT_FOUND.getCode()));

        BigDecimal usedSecuritiesCount = symbolRepository.sumAllUsedSecurities(eSymbol.getSymbolType());

        ECredit eCredit =  gamCreditLimitComponent.getCredit(SymbolType.fromValue(eSymbol.getSymbolType().getValue()));

        if(request.getSecuritiesCount().compareTo(usedSecuritiesCount) < 0 || request.getSecuritiesCount().compareTo(eCredit.getCreditLimit()) > 0) {
            throw new IllegalStateException("Securities count is incorrect");
        }

        ESymbol eUpdateSymbol = symbolRecordManager.markUpdating(eSymbol);

        GamBaseResponse<SymbolData> gamBaseResponse = GamBaseResponse.<SymbolData>builder().errorCode(200).errorDescription("OK").data(GamSymbolCreationService.getMockData()).build();

        try {
//            gamBaseResponse = gamSymbolClient.updateSymbol(GamClientUpdateSymbolRequest.builder()
//                    .symbol(eSymbol.getSymbol())
//                    .securitiesCount(request.getSecuritiesCount())
//                    .branchCode(eSymbol.getBranchCode()).build()).block();

            if(Objects.isNull(gamBaseResponse)) {
                throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
            }

            return symbolRecordManager.markUpdated(eUpdateSymbol, gamBaseResponse);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return false;
    }
}
