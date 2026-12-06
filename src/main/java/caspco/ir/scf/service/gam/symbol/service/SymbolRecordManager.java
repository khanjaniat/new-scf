package caspco.ir.scf.service.gam.symbol.service;

import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.symbol.GamCreateSymbolRequest;
import caspco.ir.scf.dto.gam.symbol.SymbolData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolStatus;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.gam.ECredit;
import caspco.ir.scf.model.gam.ESymbol;
import caspco.ir.scf.repository.gam.SymbolRepository;
import caspco.ir.scf.service.gam.product.service.GamCreditLimitComponent;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Component
@RequiredArgsConstructor
public class SymbolRecordManager {

    private final SymbolRepository symbolRepository;

    @Transactional(propagation = Propagation.REQUIRED)
    public ESymbol createRecord(GamCreateSymbolRequest request, ECredit eCredit) {
        ESymbol eSymbol = symbolRepository.findBySymbolTypeAndMaturityDate(SymbolType.fromValue(request.getSymbolType()),request.getMaturityDate());

        if(eSymbol != null) {
            return eSymbol;
        }

        ESymbol symbol = new ESymbol();
        symbol.setSymbolType(SymbolType.fromValue(request.getSymbolType()));
        symbol.setMaturityDate(request.getMaturityDate());
        symbol.setSecuritiesCount(request.getSecuritiesCount());
        symbol.setBranchCode(request.getBranchCode());
        symbol.setSymbolStatus(SymbolStatus.PENDING);
        symbol.setSecuritiesUsed(BigDecimal.ZERO);
        symbol.setCreditId(eCredit);
        return symbolRepository.saveAndFlush(symbol);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void markFailed(ESymbol eSymbol) {
        eSymbol.setSymbolStatus(SymbolStatus.FAILED);
        symbolRepository.saveAndFlush(eSymbol);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void markCreated(ESymbol eSymbol, GamBaseResponse<SymbolData> gamBaseResponse) {

        eSymbol.setErrorCode(gamBaseResponse.getErrorCode());
        eSymbol.setErrorDescription(gamBaseResponse.getErrorDescription());

        if(Objects.equals(gamBaseResponse.getErrorCode(), HttpStatus.OK.value())) {
            eSymbol.setSymbolStatus(SymbolStatus.ACTIVE);
            eSymbol.setSymbol(gamBaseResponse.getData().getSymbol());
        } else {
            eSymbol.setSymbolStatus(SymbolStatus.FAILED);
            eSymbol.setSecuritiesCount(BigDecimal.ZERO);
        }

        symbolRepository.save(eSymbol);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public ESymbol markUpdating(ESymbol eSymbol) {

        if(!Objects.equals(eSymbol.getSymbolStatus(), SymbolStatus.ACTIVE)){
            throw new BaseException(SYMBOL_STATUS_NOT_ACTIVE.getMessage(), SYMBOL_STATUS_NOT_ACTIVE.getCode(),fmt("symbol is not active, current status is : %s", eSymbol.getSymbolStatus()));
        }

        eSymbol.setSymbolStatus(SymbolStatus.PENDING);
        return symbolRepository.saveAndFlush(eSymbol);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean markUpdated(ESymbol eSymbol, GamBaseResponse<SymbolData> gamBaseResponse) {

        if(!Objects.equals(eSymbol.getSymbolStatus(), SymbolStatus.PENDING)) {
            throw new IllegalStateException("وضعیت در حال بروز رسانی نیست");
        }

        eSymbol.setErrorCode(gamBaseResponse.getErrorCode());
        eSymbol.setErrorDescription(gamBaseResponse.getErrorDescription());

        if(Objects.equals(gamBaseResponse.getErrorCode(), HttpStatus.OK.value())) {
            eSymbol.setSymbolStatus(SymbolStatus.ACTIVE);
            eSymbol.setSymbol(gamBaseResponse.getData().getSymbol());
            eSymbol.setPersonType(gamBaseResponse.getData().getType());
            eSymbol.setSecuritiesCount(gamBaseResponse.getData().getSecuritiesCount());
            eSymbol.setBranchCode(gamBaseResponse.getData().getBranchCode());
            symbolRepository.saveAndFlush(eSymbol);
            return true;
        }

        eSymbol.setSymbolStatus(SymbolStatus.FAILED);
        return false;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public ESymbol markDeleting(ESymbol eSymbol) {

        if(!Objects.equals(eSymbol.getSymbolStatus(), SymbolStatus.ACTIVE)){
            throw new BaseException(SYMBOL_STATUS_NOT_ACTIVE.getMessage(), SYMBOL_STATUS_NOT_ACTIVE.getCode(),fmt("symbol is not active, current status is : %s", eSymbol.getSymbolStatus()));
        }

        eSymbol.setSymbolStatus(SymbolStatus.DELETING);
        return symbolRepository.saveAndFlush(eSymbol);
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public boolean markDeleted(ESymbol eSymbol, GamBaseResponse<SymbolData> gamBaseResponse) {

        if(!Objects.equals(eSymbol.getSymbolStatus(), SymbolStatus.DELETING)){
            throw new BaseException(SYMBOL_DELETE_FORBIDDEN.getMessage(), SYMBOL_DELETE_FORBIDDEN.getCode());
        }

        eSymbol.setErrorCode(gamBaseResponse.getErrorCode());
        eSymbol.setErrorDescription(gamBaseResponse.getErrorDescription());

        if(Objects.equals(gamBaseResponse.getErrorCode(), HttpStatus.OK.value())){
            eSymbol.setSymbolStatus(SymbolStatus.DELETED);
            symbolRepository.save(eSymbol);
            return true;
        }

        symbolRepository.save(eSymbol);
        return false;
    }
}
