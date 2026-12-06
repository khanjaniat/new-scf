package caspco.ir.scf.service.gam.product.service;


import caspco.ir.scf.dto.gam.product.GamCreditData;
import caspco.ir.scf.dto.gam.product.GamCreditRequest;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.gam.ECredit;
import caspco.ir.scf.repository.gam.InstituteCreditRepository;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolUsedComponent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.MessageFormat;
import java.util.*;

import static caspco.ir.scf.exception.ErrorCode.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamCreditUpdateService {

    private final InstituteCreditRepository instituteCreditRepository;
    private final GamSymbolUsedComponent gamSymbolUsedComponent;

    @Transactional
    public void upsertCredit(GamCreditRequest request) {
        List<ECredit> eCredits = instituteCreditRepository.findAllByCreditTypes(List.of(SymbolType.CSD,SymbolType.CBI));

        if (eCredits.isEmpty()) {
            List<ECredit> newCredits = createCredit(request.getCreditData());
            instituteCreditRepository.saveAll(newCredits);
        }
        else {
            BigDecimal totalCredit =  request.getCreditData().stream().map(GamCreditData::getCreditLimit).filter(Objects::nonNull).reduce(BigDecimal.ZERO, BigDecimal::add);

            ECredit eLimitCredit = instituteCreditRepository.findBySymbolType(SymbolType.LIMIT_INQ);

            if(totalCredit.compareTo(eLimitCredit.getAvailableCredit()) > 0) {
                throw new BaseException(EXCEED_TOTAL_CREDIT_LIMIT.getMessage(), EXCEED_TOTAL_CREDIT_LIMIT.getCode());
            }

            Map<SymbolType, BigDecimal> usedSecuritiesMap = gamSymbolUsedComponent.getUsedSecurities(List.of(SymbolType.CBI,SymbolType.CSD));

            eCredits.forEach( entity -> {
                GamCreditData inputCreditDate = request.getCreditData().stream().filter(data -> data.getCreditType().equals(entity.getSymbolType().getValue())).findFirst()
                        .orElseThrow(() -> new BaseException(INVALID_CREDIT_TYPE.getMessage(), INVALID_CREDIT_TYPE.getCode()));

                if(inputCreditDate.getCreditLimit().compareTo(usedSecuritiesMap.get(entity.getSymbolType())) < 0) {
                    throw new BaseException(MessageFormat.format(EXCEED_CREDIT_TYPE.getMessage(),SymbolType.getTitle(entity.getSymbolType().getValue()),usedSecuritiesMap.get(entity.getSymbolType())), EXCEED_CREDIT_TYPE.getCode());
                }

                entity.setCreditLimit(inputCreditDate.getCreditLimit());
            });
            instituteCreditRepository.saveAll(eCredits);
        }
    }

    private static List<ECredit> createCredit(List<GamCreditData> creditData) {

        List<ECredit> eCredits = new ArrayList<>();

        creditData.forEach( data -> {
            ECredit eCredit = ECredit.builder()
                    .symbolType(SymbolType.fromValue(data.getCreditType()))
                    .creditLimit(data.getCreditLimit()).build();
            eCredits.add(eCredit);
        });

        return eCredits;
    }
}
