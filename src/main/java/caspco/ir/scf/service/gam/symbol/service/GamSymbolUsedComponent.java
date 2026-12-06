package caspco.ir.scf.service.gam.symbol.service;


import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.repository.gam.SymbolRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamSymbolUsedComponent {

    private final SymbolRepository symbolRepository;

    public Map<SymbolType, BigDecimal> getUsedSecurities(List<SymbolType> symbolTypes) {

        Map<SymbolType, BigDecimal> usedSecuritiesMap = new HashMap<>();

        symbolTypes.forEach( symbolType -> {
            BigDecimal usedSecurities = symbolRepository.sumAllUsedSecurities(symbolType);
            usedSecuritiesMap.put(symbolType, usedSecurities);
        });

        return usedSecuritiesMap;
    }
}
