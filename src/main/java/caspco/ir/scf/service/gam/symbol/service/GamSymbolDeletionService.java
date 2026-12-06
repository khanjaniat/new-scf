package caspco.ir.scf.service.gam.symbol.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.SymbolData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolStatus;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.gam.ESymbol;
import caspco.ir.scf.repository.gam.SymbolRepository;
import caspco.ir.scf.service.gam.symbol.api.GamSymbolClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ErrorCode.SYMBOL_NULL_RESPONSE;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSymbolDeletionService {

    private final GamSymbolClient gamSymbolClient;
    private final SymbolRecordManager symbolRecordManager;
    private final SymbolRepository symbolRepository;

    @Transactional
    public boolean deleteSymbol(Long SymbolId) {

        symbolRepository.lockTableExclusive();

        ESymbol eSymbol = symbolRepository.findById(SymbolId).orElseThrow(() -> new BaseException(SYMBOL_NOT_FOUND.getMessage(), SYMBOL_NOT_FOUND.getCode()));

        if(Objects.equals(eSymbol.getSymbolStatus(), SymbolStatus.DELETED)) {
            //نماد از قبل حذف شده است
            throw new IllegalStateException();
        }

        if(eSymbol.getSecuritiesUsed().compareTo(BigDecimal.ZERO) > 0) {
            throw new IllegalArgumentException("symbol already in use");
        }

        ESymbol eMarkedSymbol = symbolRecordManager.markDeleting(eSymbol);

        GamBaseResponse<SymbolData> gamBaseResponse = GamBaseResponse.<SymbolData>builder().errorCode(200).errorDescription("OK").data(GamSymbolCreationService.getMockData()).build();

        try {
//            GamBaseResponse<SymbolData> gamBaseResponse = gamSymbolClient.deleteSymbol(GamDeleteSymbolRequest.builder()
//                    .symbol(eSymbol.getSymbol())
//                    .branchCode(eSymbol.getBranchCode()).build()).block();

            if(Objects.isNull(gamBaseResponse)) {
                throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
            }

            return symbolRecordManager.markDeleted(eMarkedSymbol, gamBaseResponse);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }

        return false;
    }
}
