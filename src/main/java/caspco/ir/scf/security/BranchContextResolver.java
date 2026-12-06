package caspco.ir.scf.security;

import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.repository.ProviderBranchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BranchContextResolver {

    private final ProviderBranchRepository providerBranchRepository;

    public Optional<BranchContext> resolve(String branchCode) {
        if (branchCode == null || branchCode.isBlank()) {
            return Optional.empty();
        }

        Optional<ProviderBranch> branch = providerBranchRepository.findByBranchCode(branchCode.trim());
        if (branch.isEmpty()) {
            log.warn("No provider branch found for branchCode '{}'", branchCode);
            return Optional.empty();
        }

        ProviderBranch providerBranch = branch.get();
        Long branchId = providerBranch.getProviderBranchId() != null
                ? providerBranch.getProviderBranchId().longValue()
                : null;
        Long companyId = providerBranch.getCompanyId() != null
                ? providerBranch.getCompanyId().longValue()
                : null;

        if (branchId == null) {
            log.warn("Provider branch for branchCode '{}' has no providerBranchId", branchCode);
            return Optional.empty();
        }

        return Optional.of(new BranchContext(branchId, companyId));
    }
}
