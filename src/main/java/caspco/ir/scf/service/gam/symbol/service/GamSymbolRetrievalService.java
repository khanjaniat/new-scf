package caspco.ir.scf.service.gam.symbol.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.GamFetchSymbolRequest;
import caspco.ir.scf.dto.gam.symbol.GamGetSymbolResponse;
import caspco.ir.scf.dto.gam.symbol.SymbolData;
import caspco.ir.scf.dto.gam.symbol.SymbolTypeData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.gam.ESymbol;
import caspco.ir.scf.repository.gam.SymbolRepository;
import caspco.ir.scf.service.gam.symbol.api.GamSymbolClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

import static caspco.ir.scf.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSymbolRetrievalService {

    private final GamSymbolClient gamSymbolClient;
    private final SymbolRepository symbolRepository;

    public SymbolData fetchSymbol(GamFetchSymbolRequest request) {

        GamBaseResponse<SymbolData> gamBaseResponse = gamSymbolClient.getSymbol(request).block();

        if(Objects.isNull(gamBaseResponse)) {
            throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
        }

        if(Objects.equals(gamBaseResponse.getErrorCode(),HttpStatus.OK.value())) {
            return gamBaseResponse.getData();
        }

        throw new BaseException(SYMBOL_NOT_CREATED_IN_CBI.getMessage(),SYMBOL_NOT_CREATED_IN_CBI.getCode());
    }

    @Transactional(readOnly = true)
    public List<GamGetSymbolResponse> getSymbol() {

        List<ESymbol> eSymbols = symbolRepository.findAll();

        List<GamGetSymbolResponse> symbolDataList = new ArrayList<>();

        eSymbols.forEach(eSymbol -> {
            GamGetSymbolResponse symbolData = GamGetSymbolResponse.builder()
                    .symbolId(eSymbol.getSymbolId())
                    .type(eSymbol.getPersonType())
                    .symbol(eSymbol.getSymbol())
                    .symbolType(SymbolType.getTitle(eSymbol.getSymbolType().getValue()))
                    .maturityDate(eSymbol.getMaturityDate())
                    .securitiesCount(eSymbol.getSecuritiesCount())
                    .branchCode(eSymbol.getBranchCode())
                    .symbolStatus(eSymbol.getSymbolStatus().getFaTitle()).build();

            symbolDataList.add(symbolData);
        });

        return symbolDataList;
    }

    @Transactional(readOnly = true)
    public ESymbol getValidSymbol(SymbolType symbolType, String maturityDate, BigDecimal requestedSecuritiesCount) {

        ESymbol eSymbol = symbolRepository.findBySymbolTypeAndMaturityDate(symbolType,maturityDate);

        GamFetchSymbolRequest fetchSymbolRequest = GamFetchSymbolRequest.builder().symbol(eSymbol.getSymbol()).build();

        SymbolData symbolData = fetchSymbol(fetchSymbolRequest);

        if(symbolData == null) {
            throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
        }

//        if(!Objects.equals(eSymbol.getStatusId(), SymbolStatus.CREATED.getValue()) &&
//                !Objects.equals(eSymbol.getStatusId(), SymbolStatus.UPDATED.getValue()) &&
//                !Objects.equals(eSymbol.getStatusId(), SymbolStatus.INUSE.getValue())) {
//
//            throw new BaseException(SYMBOL_INVALID_STATUS.getMessage(), SYMBOL_INVALID_STATUS.getCode());
//        }

        final BigDecimal availableSecuritiesCount = eSymbol.getSecuritiesCount().subtract(eSymbol.getSecuritiesUsed());

        if(requestedSecuritiesCount.compareTo(availableSecuritiesCount) < 0) {
            throw new BaseException(MessageFormat.format(SYMBOL_INVALID_STATUS.getMessage(),availableSecuritiesCount), SYMBOL_INVALID_STATUS.getCode());
        }

        return eSymbol;
    }

    public List<SymbolTypeData> getAllSymbolTypes() {
        return Arrays.stream(SymbolType.values()).filter(SymbolType::isVisible).map(type -> SymbolTypeData.builder().value(type.getValue()).faTitle(type.getFaTitle()).build()).toList();
    }
}
