package caspco.ir.scf.service.gam.product.service;


import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.product.GamCreditData;
import caspco.ir.scf.dto.gam.product.InstituteCreditData;
import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.gam.ECredit;
import caspco.ir.scf.repository.gam.InstituteCreditRepository;
import caspco.ir.scf.service.gam.product.api.GamProductClient;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolUsedComponent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static caspco.ir.scf.exception.ErrorCode.SYMBOL_NULL_RESPONSE;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamCreditRetrievalService {

    @Value("${gam.unit-value.rials}")
    private BigDecimal unitValueInRials;
    private final GamProductClient gamProductClient;
    private final InstituteCreditRepository instituteCreditRepository;
    private final GamSymbolUsedComponent gamSymbolUsedComponent;

    public InstituteCreditData fetchInstituteCredit() {

        GamBaseResponse<InstituteCreditData> gamBaseResponse = gamProductClient.getInstituteCredit().block();

        if(Objects.isNull(gamBaseResponse) || !Objects.equals(gamBaseResponse.getErrorCode(), HttpStatus.OK.value())) {
            throw new BaseException(SYMBOL_NULL_RESPONSE.getMessage(), SYMBOL_NULL_RESPONSE.getCode());
        }

        return gamBaseResponse.getData();
    }

    public GamCreditData inquiryInstituteCredit() {

        ECredit eCredit = instituteCreditRepository.findBySymbolType(SymbolType.LIMIT_INQ);

//        InstituteCreditData inquiryData = fetchInstituteCredit();

//        if(eCredit == null) {
//            eCredit = ECredit.builder()
//                    .creditType(GamCreditType.LIMIT_INQ)
//                    .creditLimit(new BigDecimal(inquiryData.getCreditLimit()))
//                    .availableCredit(new BigDecimal(inquiryData.getAvailableCredit()))
//                    .build();
//        } else {
//            eCredit.setCreditLimit(new BigDecimal(inquiryData.getCreditLimit()));
//            eCredit.setAvailableCredit(new BigDecimal(inquiryData.getAvailableCredit()));
//        }

        if(eCredit == null) {
            eCredit = ECredit.builder()
                    .symbolType(SymbolType.LIMIT_INQ)
                    .creditLimit(new BigDecimal(850000000))
                    .availableCredit(new BigDecimal(750000000))
                    .build();
        } else {
            eCredit.setCreditLimit(new BigDecimal(9500000000L));
            eCredit.setAvailableCredit(new BigDecimal(750000000));
        }

        instituteCreditRepository.save(eCredit);

        return GamCreditData.builder().creditType(eCredit.getSymbolType().getValue()).creditLimit(eCredit.getCreditLimit()).remainedCredit(eCredit.getAvailableCredit()).build();
    }

    public List<GamCreditData> getAllCredit() {
        List<ECredit> eCredits = instituteCreditRepository.findAllByCreditTypes(List.of(SymbolType.CSD,SymbolType.CBI));

        if(eCredits.isEmpty()) {
            List<GamCreditData> creditDataList = new ArrayList<>();

            GamCreditData csdCredit = GamCreditData.builder().creditType(SymbolType.CSD.getValue())
                    .creditLimit(BigDecimal.ZERO)
                    .remainedCredit(BigDecimal.ZERO)
                    .creditLimitCount(BigDecimal.ZERO)
                    .remainedCreditCount(BigDecimal.ZERO).build();

            GamCreditData cbiCredit = GamCreditData.builder().creditType(SymbolType.CBI.getValue())
                    .creditLimit(BigDecimal.ZERO)
                    .remainedCredit(BigDecimal.ZERO)
                    .creditLimitCount(BigDecimal.ZERO)
                    .remainedCreditCount(BigDecimal.ZERO).build();

            creditDataList.add(csdCredit);
            creditDataList.add(cbiCredit);
            return creditDataList;
        }

        Map<SymbolType, BigDecimal> usedSecuritiesMap = gamSymbolUsedComponent.getUsedSecurities(List.of(SymbolType.CSD, SymbolType.CBI));

        return eCredits.stream().map(entity -> {
            BigDecimal remainedCreditCount = entity.getCreditLimit().subtract(usedSecuritiesMap.get(entity.getSymbolType()));
            return GamCreditData.builder()
                .creditType(entity.getSymbolType().getValue())
                .creditLimit(entity.getCreditLimit())
                .remainedCredit(remainedCreditCount.multiply(unitValueInRials))
                .creditLimitCount(entity.getCreditLimit().divide(unitValueInRials,2, RoundingMode.HALF_UP))
                .remainedCreditCount(remainedCreditCount)
                .build();}).toList();
    }
}
