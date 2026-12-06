package caspco.ir.scf.service.gam.product.service;


import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.model.gam.ECredit;
import caspco.ir.scf.repository.gam.InstituteCreditRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
public class GamCreditLimitComponent {

    private final InstituteCreditRepository instituteCreditRepository;

    @Transactional(readOnly = true)
    public ECredit getCredit(SymbolType symbolType) {
        ECredit eCredit = instituteCreditRepository.findBySymbolType(symbolType);

        if(eCredit==null) {
            throw  new RuntimeException("credit is null");
        }

        return eCredit;
    }
}
