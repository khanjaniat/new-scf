package caspco.ir.scf.service;

import caspco.ir.scf.dto.ProviderBranchAccountRequestDTO;
import caspco.ir.scf.dto.ProviderBranchAccountResponseDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.CreditType;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.model.ProviderBranchAccount;
import caspco.ir.scf.repository.CreditTypeRepository;
import caspco.ir.scf.repository.ProviderBranchAccountRepository;
import caspco.ir.scf.repository.ProviderBranchRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Objects;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminProviderBranchAccountService {

    private final ProviderBranchAccountRepository providerBranchAccountRepository;
    private final ProviderBranchRepository providerBranchRepository;
    private final CreditTypeRepository creditTypeRepository;

    @Transactional
    public ProviderBranchAccountResponseDTO addProviderBranchAccount(ProviderBranchAccountRequestDTO requestDTO) {
        BigDecimal providerBranchId = Objects.requireNonNull(requestDTO.getProviderBranchId());
        BigDecimal creditTypeId = Objects.requireNonNull(requestDTO.getCreditType());

        ProviderBranch providerBranch = providerBranchRepository.findById(providerBranchId)
                .orElseThrow(() -> new BaseException("شعبه یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("addProviderBranchAccount providerBranchId=%s", providerBranchId)));

        CreditType creditType = creditTypeRepository.findById(creditTypeId)
                .orElseThrow(() -> new BaseException("نوع اعتبار یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("addProviderBranchAccount creditTypeId=%s", creditTypeId)));

        if (creditType.getStatus() == null || creditType.getStatus().compareTo(BigDecimal.ONE) != 0) {
            throw new BaseException("نوع اعتبار فعال نیست", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("addProviderBranchAccount creditTypeId=%s status=%s",
                            creditTypeId, creditType.getStatus()));
        }

        ProviderBranchAccount account = providerBranchAccountRepository.findById(providerBranchId)
                .orElse(ProviderBranchAccount.builder()
                        .providerBranchId(providerBranchId)
                        .providerBranch(providerBranch)
                        .build());

        account.setBranchIban(requestDTO.getBranchIban().trim());
        account.setCreditType(creditTypeId);
        account.setCreditTypeEntity(creditType);
        account.setStatus(BigDecimal.ONE);

        ProviderBranchAccount savedAccount = providerBranchAccountRepository.save(account);
        log.info("Provider branch account saved successfully for providerBranchId: {}",
                savedAccount.getProviderBranchId());

        return ProviderBranchAccountResponseDTO.builder()
                .providerBranchId(savedAccount.getProviderBranchId())
                .branchIban(savedAccount.getBranchIban())
                .creditType(savedAccount.getCreditType())
                .status(savedAccount.getStatus())
                .createDate(savedAccount.getCreateDate())
                .modifyDate(savedAccount.getModifyDate())
                .build();
    }
}
