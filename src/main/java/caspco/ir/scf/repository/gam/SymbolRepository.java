package caspco.ir.scf.repository.gam;


import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.model.gam.ESymbol;
import jakarta.persistence.LockModeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface SymbolRepository extends JpaRepository<ESymbol, Long> {

    @Modifying
    @Query(value = "lock table SYMBOL in exclusive mode",nativeQuery = true)
    void lockTableExclusive();

    ESymbol findBySymbolTypeAndMaturityDate(SymbolType symbolType, String maturityDate);

    List<ESymbol> findAllBySymbolType(SymbolType symbolType);

    @Query("select COALESCE(sum(t.securitiesUsed),0) from ESymbol t where t.symbolType = :symbolType")
    BigDecimal sumAllUsedSecurities(@Param("symbolType") SymbolType symbolType);

    ESymbol findBySymbol(String symbol);
}