package caspco.ir.scf.service;

import caspco.ir.scf.dto.ProviderBranchRequestDTO;
import caspco.ir.scf.dto.ProviderBranchResponseDTO;
import caspco.ir.scf.dto.ProviderUserDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.CreditTypeRepository;
import caspco.ir.scf.repository.ProviderBranchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminBranchService {

    private final ProviderBranchRepository providerBranchRepository;
    private final CompanyRepository companyRepository;
    private final CreditTypeRepository creditTypeRepository;

    @Transactional(readOnly = true)
    public List<CreditType> getCreditTypesWithStatusActive() {
        return creditTypeRepository.findByStatusOrderByCreditTypeId(BigDecimal.ONE);
    }

    @Transactional(readOnly = true)
    public List<ProviderBranchResponseDTO> getAllBranches() {
        log.debug("Getting all branches");

        Optional<List<ProviderBranch>> branches = providerBranchRepository.findByStatus(BigDecimal.ONE);


        //TODO
        if (!branches.isPresent()) {

        }

        return branches.get().stream()
                .map(ProviderBranch::toProviderBranchResponseDTO)
                .collect(Collectors.toList());
    }


    @Transactional
    public ProviderBranchResponseDTO addBranch(ProviderBranchRequestDTO requestDTO, BigDecimal companyId) {
        log.debug("Adding or updating branch with code: {}, companyId: {}", requestDTO.getBranchCode(), companyId);

        // Verify company exists
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> {
                    log.warn("Company not found with ID: {}", companyId);
                    return new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                            fmt("addBranch companyId=%s", companyId));
                });

        // Check if company is a provider (isProvider == 1)
        if (company.getIsProvider() != 1) {
            log.warn("Company is not a provider. Company ID: {}, isProvider: {}", companyId, company.getIsProvider());
            throw new BaseException("فقط شرکت‌های تامین‌کننده می‌توانند شعبه ایجاد کنند", ErrorCode.CREATION_NOT_ALLOWED.getCode(),
                    fmt("addBranch companyId=%s isProvider=%s branchCode=%s", companyId, company.getIsProvider(), requestDTO.getBranchCode()));
        }

        // Check if branch code already exists
        ProviderBranch existingBranch = providerBranchRepository.findByBranchCode(requestDTO.getBranchCode())
                .orElse(null);

        ProviderBranch branch;
        boolean isUpdate = existingBranch != null;

        if (isUpdate) {
            // Update existing branch
            log.info("Updating existing branch with code: {}, ID: {}",
                    requestDTO.getBranchCode(), existingBranch.getProviderBranchId());

            existingBranch.setBranchName(requestDTO.getBranchName());
            existingBranch.setBranchSwiftCode(requestDTO.getBranchSwiftCode());
            existingBranch.setAddress(requestDTO.getAddress());
            existingBranch.setPostalCode(requestDTO.getPostalCode());
            existingBranch.setCompanyId(companyId);
            existingBranch.setCompany(company);

            // Keep existing status on update (don't change it)

            // Update modify date
            existingBranch.setModifyDate(LocalDateTime.now());

            branch = existingBranch;
        } else {
            // Create new branch
            log.info("Creating new branch with code: {}", requestDTO.getBranchCode());

            branch = ProviderBranch.builder()
                    .branchCode(requestDTO.getBranchCode())
                    .branchName(requestDTO.getBranchName())
                    .branchSwiftCode(requestDTO.getBranchSwiftCode())
                    .address(requestDTO.getAddress())
                    .postalCode(requestDTO.getPostalCode())
                    .companyId(companyId)
                    .company(company)
                    .status(BigDecimal.ONE) // Always set to 1 (active) for new branches
                    .createDate(LocalDateTime.now())
                    .build();
        }

        ProviderBranch savedBranch = providerBranchRepository.save(branch);

        log.info("Branch {} successfully with ID: {}", isUpdate ? "updated" : "created", savedBranch.getProviderBranchId());

        return savedBranch.toProviderBranchResponseDTO();
    }


    @Transactional
    public ProviderBranchResponseDTO disableBranch(BigDecimal branchCode) {
        log.debug("Disabling branch with code: {}", branchCode);

        ProviderBranch branch = providerBranchRepository.findById(branchCode)
                .orElseThrow(() -> {
                    log.warn("Branch not found with code: {}", branchCode);
                    return new BaseException("شعبه با کد مشخص شده یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                            fmt("disableBranch branchCode=%s", branchCode));
                });

        branch.setStatus(BigDecimal.ZERO); // Set status to 0 (inactive)
        branch.setModifyDate(LocalDateTime.now());

        ProviderBranch updatedBranch = providerBranchRepository.save(branch);

        log.info("Branch disabled successfully with code: {}, ID: {}", branchCode, updatedBranch.getProviderBranchId());

        return updatedBranch.toProviderBranchResponseDTO();
    }


    @Transactional
    public List<Object> getProviderUser() {

        List<Company> allByIsProvider = companyRepository.findAllByIsProvider(1);


        List<Object> dtos = allByIsProvider.stream()
                .map(Company::toProviderBranchResponseDTO)
                .collect(Collectors.toList());

        return dtos;

    }
}

