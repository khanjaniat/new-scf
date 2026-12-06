package caspco.ir.scf.repository.gam;

import caspco.ir.scf.dto.gam.symbol.type.SymbolType;
import caspco.ir.scf.model.gam.ECredit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InstituteCreditRepository extends JpaRepository<ECredit, Long> {

    @Query("select t from ECredit t where t.symbolType in :symbolTypes")
    List<ECredit> findAllByCreditTypes(@Param("symbolTypes") List<SymbolType> symbolTypes);

    ECredit findBySymbolType(SymbolType creditType);
}
