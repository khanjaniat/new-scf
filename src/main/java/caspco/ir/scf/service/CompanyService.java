package caspco.ir.scf.service;


import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ErrorCode.USER_NOT_EXIST;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanyAccounts;
import caspco.ir.scf.model.CompanyDocuments;
import caspco.ir.scf.model.CompanySignature;
import caspco.ir.scf.model.User;
import caspco.ir.scf.repository.CompanyAccountsRepository;
import caspco.ir.scf.repository.CompanyDocumentsRepository;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.CompanySignatureRepository;
import caspco.ir.scf.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Blob;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyService {

    private final CompanyRepository companyRepository;
    private final CompanyAccountsRepository companyAccountsRepository;
    private final CompanyDocumentsRepository companyDocumentsRepository;
    private final CompanySignatureRepository companySignatureRepository;
    private final UserRepository userRepository;


    @Transactional(readOnly = true)
    public PageResponse<CompanyListItemDTO> getAllCompanies(int page, int size, String sortBy, String sortDir) {
        if (page < 0) page = 0;
        if (size <= 0) size = 10;
        if (size > 100) size = 100;

        Sort sort = Sort.by(Sort.Direction.fromString(sortDir != null ? sortDir.toUpperCase() : "ASC"),
                sortBy != null && !sortBy.isEmpty() ? sortBy : "createDate");
        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Company> companyPage = companyRepository.findAll(pageable);
        List<CompanyListItemDTO> content = companyPage.getContent().stream()
                .map(this::mapToCompanyListItemDTO)
                .collect(Collectors.toList());

        return PageResponse.<CompanyListItemDTO>builder()
                .content(content)
                .pageNumber(companyPage.getNumber())
                .pageSize(companyPage.getSize())
                .totalElements(companyPage.getTotalElements())
                .totalPages(companyPage.getTotalPages())
                .first(companyPage.isFirst())
                .last(companyPage.isLast())
                .build();
    }


    @Transactional(readOnly = true)
    public UserOwnRegistrationDataDTO getOwnRegistrationData(BigDecimal companyId, BigDecimal userId) {
        boolean isSignature = false;
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getOwnRegistrationData companyId=%s", companyId)));


        Optional<User> userbyId = userRepository.findById(userId);

        if (!userbyId.isPresent()) {
            throw new BaseException(
                    USER_NOT_EXIST.getMessage(),
                    ErrorCode.USER_NOT_EXIST.getCode(),
                    fmt("getOwnRegistrationData  userId=%s companyId=%s", userId, companyId));
        }

        User user = userbyId.get();

        if (user.getIsSignature().compareTo(BigDecimal.ONE) == 0) {
            isSignature = true;
        }

        return UserOwnRegistrationDataDTO.builder()
                .company(mapToCompanyListItemDTO(company))
                .companyAccounts(companyAccountsRepository.findByCompanyId(companyId).stream()
                        .map(this::mapToCompanyAccountsDTO)
                        .collect(Collectors.toList()))
                .companySignatures(companySignatureRepository.findByCompanyId(companyId).stream()
                        .map(this::mapToCompanySignatureResponseDTO)
                        .collect(Collectors.toList()))
                .companyDocuments(companyDocumentsRepository.findByCompanyId(companyId).stream()
                        .map(this::mapToCompanyDocumentDTO)
                        .collect(Collectors.toList()))
                .companyUsers(userRepository.findAllByCompanyId(companyId).stream()
                        .map(this::mapToUserDTO)
                        .collect(Collectors.toList()))
                .isSignature(isSignature)
                .build();
    }


//    @Transactional(readOnly = true)
//    public Company getCompanyData(BigDecimal companyId) {
//        Company company = companyRepository.findById(companyId)
//                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
//                        fmt("getOwnRegistrationData companyId=%s", companyId)));
//
//        return company;
//    }


    @Transactional(readOnly = true)
    public List<CompanyAccountsDTO> getCompanyAccounts(BigDecimal companyId) {
        companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getCompanyAccounts companyId=%s", companyId)));

        return companyAccountsRepository.findByCompanyId(companyId).stream()
                .map(this::mapToCompanyAccountsDTO)
                .collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public List<CompanyDocumentDTO> getCompanyDocuments(BigDecimal companyId) {
        companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getCompanyDocuments companyId=%s", companyId)));

        return companyDocumentsRepository.findByCompanyId(companyId).stream()
                .map(this::mapToCompanyDocumentDTO)
                .collect(Collectors.toList());
    }


    @Transactional(readOnly = true)
    public List<CompanySignatureResponseDTO> getCompanySignatures(BigDecimal companyId) {
        companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getCompanySignatures companyId=%s", companyId)));

        return companySignatureRepository.findByCompanyId(companyId).stream()
                .map(this::mapToCompanySignatureResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public RegistrationCompletionStatusDTO getRegistrationCompletionStatus(BigDecimal companyId) {
        Company company = findCompanyOrThrow(companyId);
        User user = findRegistrationUserForCompany(companyId);
        return buildRegistrationCompletionStatus(user, company);
    }

    @Transactional
    public RegistrationCompletionStatusDTO resetRegistrationCompletion(
            BigDecimal companyId,
            ResetRegistrationCompletionRequestDTO request) {

        if (request == null
                || (!request.isResetUserComplete()
                && !request.isResetBusinessComplete()
                && !request.isResetSignatureComplete()
                && !request.isResetBankComplete())) {
            throw new BaseException("حداقل یک مورد برای بازنشانی انتخاب شود", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resetRegistrationCompletion companyId=%s emptyRequest", companyId));
        }

        Company company = findCompanyOrThrow(companyId);
        User user = findRegistrationUserForCompany(companyId);

        if (request.isResetUserComplete()) {
            resetFlagToZeroIfOne(user.getIsComplete(), "اطلاعات کاربر", () -> user.setIsComplete(BigDecimal.ZERO));
        }
        if (request.isResetBusinessComplete()) {
            resetFlagToZeroIfOne(company.getBussinessIsComplete(), "اطلاعات کسب‌وکار",
                    () -> company.setBussinessIsComplete(BigDecimal.ZERO));
        }
        if (request.isResetSignatureComplete()) {
            resetFlagToZeroIfOne(company.getSignatureIsComplete(), "امضا",
                    () -> company.setSignatureIsComplete(BigDecimal.ZERO));
        }
        if (request.isResetBankComplete()) {
            resetFlagToZeroIfOne(company.getBankIsComplete(), "حساب بانکی",
                    () -> company.setBankIsComplete(BigDecimal.ZERO));
        }

        userRepository.save(user);
        companyRepository.save(company);

        return buildRegistrationCompletionStatus(user, company);
    }

    private Company findCompanyOrThrow(BigDecimal companyId) {
        return companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("findCompanyOrThrow companyId=%s", companyId)));
    }

    private User findRegistrationUserForCompany(BigDecimal companyId) {
        return userRepository.findFirstByCompanyIdOrderByUserIdAsc(companyId)
                .orElseThrow(() -> new BaseException("کاربر ثبت‌نام شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("findRegistrationUserForCompany companyId=%s", companyId)));
    }

    private void resetFlagToZeroIfOne(BigDecimal currentValue, String fieldLabel, Runnable resetAction) {
        if (!isCompleteFlag(currentValue)) {
            throw new BaseException(
                    "فقط امکان بازنشانی " + fieldLabel + " از وضعیت تکمیل (۱) به ناتمام (۰) وجود دارد",
                    ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("resetFlagToZeroIfOne field=%s currentValue=%s", fieldLabel, currentValue));
        }
        resetAction.run();
    }

    private RegistrationCompletionStatusDTO buildRegistrationCompletionStatus(User user, Company company) {
        String currentStep = resolveCurrentRegistrationStep(
                user.getIsComplete(),
                company.getBussinessIsComplete(),
                company.getSignatureIsComplete(),
                company.getBankIsComplete());

        return RegistrationCompletionStatusDTO.builder()
                .userId(user.getUserId())
                .companyId(company.getCompanyId())
                .userIsComplete(user.getIsComplete())
                .bussinessIsComplete(company.getBussinessIsComplete())
                .signatureIsComplete(company.getSignatureIsComplete())
                .bankIsComplete(company.getBankIsComplete())
                .currentStep(currentStep)
                .registrationComplete("COMPLETE".equals(currentStep))
                .build();
    }

    private String resolveCurrentRegistrationStep(
            BigDecimal userIsComplete,
            BigDecimal bussinessIsComplete,
            BigDecimal signatureIsComplete,
            BigDecimal bankIsComplete) {
        if (!isCompleteFlag(userIsComplete)) {
            return "USER";
        }
        if (!isCompleteFlag(bussinessIsComplete)) {
            return "BUSINESS";
        }
        if (!isCompleteFlag(signatureIsComplete)) {
            return "SIGNATURE";
        }
        if (!isCompleteFlag(bankIsComplete)) {
            return "BANK";
        }
        return "COMPLETE";
    }

    private static boolean isCompleteFlag(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ONE) == 0;
    }

    private CompanyListItemDTO mapToCompanyListItemDTO(Company c) {
        String companyTypeStr = c.getCompanyType() != null ? c.getCompanyType().name() : null;
        return CompanyListItemDTO.builder()
                .companyId(c.getCompanyId())
                .name(c.getName())
                .customeName(c.getCustomeName())
                .enName(c.getEnName())
                .nationalId(c.getNationalId())
                .companyType(companyTypeStr)
                .status(c.getStatus())
                .phone(c.getPhone())
                .email(c.getEmail())
                .address(c.getAddress())
                .postalCode(c.getPostalCode())
                .createDate(c.getCreateDate())

                .registerId(c.getRegisterId())
                .birthCityCode(c.getBirthCityCode())
                .birthDate(c.getBirthdate())
                .registrationCityCode(c.getRegistrationCityCode())
                .genderType(c.getGenderType())
                .webSite(c.getWebsite())
                .fax(c.getFax())
                .bussinessIscomplete(c.getBussinessIsComplete())
                .signatureIscomplete(c.getSignatureIsComplete())
                .bankIscomplete(c.getBankIsComplete())
                .isProvider(c.getIsProvider())

                .build();
    }

    private CompanyAccountsDTO mapToCompanyAccountsDTO(CompanyAccounts a) {
        return CompanyAccountsDTO.builder()
                .bankAccountsId(a.getBankAccountsId())
                .companyId(a.getCompanyId())
                .name(a.getName())
                .iban(a.getIban())
                .accountNumber(a.getAccountNumber())
                .isPrimary(a.getIsPrimary())
                .status(a.getStatus())
                .cif(a.getCif())
                .shahabCode(a.getShahabCode())
                .build();
    }

    private CompanyDocumentDTO mapToCompanyDocumentDTO(CompanyDocuments d) {
        String documentBase64 = null;
        Blob blob = d.getDocuments();
        if (blob != null) {
            try {
                long length = blob.length();
                if (length > 0 && length <= Integer.MAX_VALUE) {
                    byte[] bytes = blob.getBytes(1, (int) length);
                    documentBase64 = Base64.getEncoder().encodeToString(bytes);
                }
            } catch (Exception e) {
                log.error("Could not convert document blob to base64 for companyDocumentId: {}", d.getCompanyBusinessId(), e);
            }
        }

        return CompanyDocumentDTO.builder()
                .companyDocumentsId(d.getCompanyBusinessId())
                .companyId(d.getCompanyId())
                .companyDocumentsType(d.getCompanyDocumentsType())
                .documentBase64(documentBase64)
                .status(d.getStatus())
                .createDate(d.getCreateDate())
                .modifyDate(d.getModifyDate())
                .build();
    }

    private CompanySignatureResponseDTO mapToCompanySignatureResponseDTO(CompanySignature s) {
        return CompanySignatureResponseDTO.builder()
                .companySignatureId(s.getCompanySignatureId())
                .conditionId(s.getConditionId())
                .clientId(s.getCif())
                .nationalCode(s.getNationalCode())
                .clientName(s.getClientName())
                .status(s.getStatus())
                .place(s.getPlace())
                .signNeedNo(s.getSignNeedNo())
                .stamp(s.getStamp())
                .build();
    }

    public PageResponse<CompanySearchResultDTO> searchCompany(String name, String nationalId, BigDecimal companyType,
                                                              Pageable pageable) {
        String nameParam = (name != null && !name.isBlank()) ? name.trim() : null;
        String nationalIdParam = (nationalId != null && !nationalId.isBlank()) ? nationalId.trim() : null;


        Page<Company> page = companyRepository.searchByNameOrNationalIdOrcompanyType(
                nameParam, nationalIdParam, CompanyType.fromDbValue(companyType), pageable);

        List<CompanySearchResultDTO> content = page.getContent().stream()
                .map(c -> CompanySearchResultDTO.builder()
                        .companyId(c.getCompanyId())
                        .name(c.getName())
                        .customeName(c.getCustomeName())
                        .nationalId(c.getNationalId())
                        .createDate(c.getCreateDate())
                        .activityAria(c.getAreaAtivity())
                        .postCode(c.getPostalCode())
                        .build())
                .collect(Collectors.toList());

        return PageResponse.<CompanySearchResultDTO>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .first(page.isFirst())
                .last(page.isLast())
                .build();
    }


    private BranchUserCreatedResponseDTO mapToUserDTO(User u) {


        return BranchUserCreatedResponseDTO.builder()
                .userId(u.getUserId())
                .username(u.getUsername())
                .mobile(u.getMobile())
                .nationalCode(u.getNationalCode())
                .name(u.getName())
                .family(u.getFamily())
                .companyId(null)
                .roleId(u.getRoleId())
                .isSignature(u.getIsSignature())
                .isActive(u.getIsActive())
                .build();
    }
}
