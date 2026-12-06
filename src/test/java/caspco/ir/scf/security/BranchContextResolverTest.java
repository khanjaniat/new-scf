package caspco.ir.scf.security;

import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.repository.ProviderBranchRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BranchContextResolverTest {

    @Mock
    private ProviderBranchRepository providerBranchRepository;

    @InjectMocks
    private BranchContextResolver branchContextResolver;

    @Test
    void resolve_returnsBranchIdAndCompanyId() {
        ProviderBranch branch = ProviderBranch.builder()
                .providerBranchId(BigDecimal.valueOf(42))
                .companyId(BigDecimal.valueOf(5))
                .branchCode("1001")
                .build();
        when(providerBranchRepository.findByBranchCode("1001")).thenReturn(Optional.of(branch));

        Optional<BranchContext> result = branchContextResolver.resolve("1001");

        assertThat(result).contains(new BranchContext(42L, 5L));
    }

    @Test
    void resolve_returnsEmptyWhenBranchCodeMissing() {
        assertThat(branchContextResolver.resolve(null)).isEmpty();
        assertThat(branchContextResolver.resolve("  ")).isEmpty();
    }

    @Test
    void resolve_returnsEmptyWhenBranchNotInDatabase() {
        when(providerBranchRepository.findByBranchCode("9999")).thenReturn(Optional.empty());

        assertThat(branchContextResolver.resolve("9999")).isEmpty();
    }
}
