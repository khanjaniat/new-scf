package caspco.ir.scf.service;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanyAccounts;
import caspco.ir.scf.model.CompanyDocuments;
import caspco.ir.scf.model.CompanySignature;
import caspco.ir.scf.repository.CompanyAccountsRepository;
import caspco.ir.scf.repository.CompanyBusinessRepository;
import caspco.ir.scf.repository.CompanyDocumentsRepository;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.CompanySignatureRepository;
import caspco.ir.scf.service.api.ParsianApiService;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import javax.sql.rowset.serial.SerialBlob;
import java.math.BigDecimal;
import java.sql.Blob;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CompanyBusinessService {

    private final CompanyBusinessRepository companyBusinessRepository;
    private final CompanyRepository companyRepository;
    private final CompanySignatureRepository companySignatureRepository;
    private final EntityManager entityManager;

    private final ParsianApiService parsianApiService;

    private final CompanyAccountsRepository companyAccountsRepository;
    private final CompanyDocumentsRepository companyDocumentsRepository;

    private static final BigDecimal REAL_BUSINESS_LICENSE_DOC_TYPE = BigDecimal.ONE;
    private static final BigDecimal LEGAL_OFFICIAL_NEWSPAPER_DOC_TYPE = BigDecimal.valueOf(2);

//    @Transactional(readOnly = true)
//    public List<CompanyBusinessDTO> getAllCompanyBusinesses() {
//        log.info("Getting all company businesses");
//        return companyBusinessRepository.findAll().stream()
//                .map(this::mapToDTO)
//                .collect(Collectors.toList());
//    }
//
//    @Transactional(readOnly = true)
//    public List<CompanyBusinessDTO> getCompanyBusinessesByCompanyId(BigDecimal companyId) {
//        log.info("Getting company businesses for companyId: {}", companyId);
//        return companyBusinessRepository.findByCompanyId(companyId).stream()
//                .map(this::mapToDTO)
//                .collect(Collectors.toList());
//    }
//
//    @Transactional(readOnly = true)
//    public CompanyBusinessDTO getCompanyBusinessById(BigDecimal companyBusinessId) {
//        log.info("Getting company business by id: {}", companyBusinessId);
//        CompanyBusiness companyBusiness = companyBusinessRepository.findById(companyBusinessId)
//                .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));
//        return mapToDTO(companyBusiness);
//    }
//
//    @Transactional
//    public CompanyBusinessDTO createCompanyBusiness(CompanyBusinessRequest request) {
//        log.info("Creating company business for companyId: {}", request.getCompanyId());
//
//        // Verify company exists
//        Company company = companyRepository.findById(request.getCompanyId())
//                .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));
//
//        CompanyBusiness companyBusiness = CompanyBusiness.builder()
//                .companyId(request.getCompanyId())
//                .company(company)
//                .businessName(request.getBusinessName())
//                .isEnable(request.getIsEnable() != null ? request.getIsEnable() : BigDecimal.ONE)
//                .areaActivity(request.getAreaActivity())
//                .phone(request.getPhone())
//                .email(request.getEmail())
//                .address(request.getAddress())
//                .postalCode(request.getPostalCode())
//                .mobile(request.getMobile())
//                .website(request.getWebsite())
//                .fax(request.getFax())
//                .build();
//
//        CompanyBusiness saved = companyBusinessRepository.save(companyBusiness);
//        log.info("Company business created with id: {}", saved.getCompanyBusinessId());
//        return mapToDTO(saved);
//    }
//
//    @Transactional
//    public CompanyBusinessDTO updateCompanyBusiness(BigDecimal companyBusinessId, CompanyBusinessRequest request) {
//        log.info("Updating company business id: {}", companyBusinessId);
//
//        CompanyBusiness companyBusiness = companyBusinessRepository.findById(companyBusinessId)
//                .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));
//
//        // Update fields
//        companyBusiness.setBusinessName(request.getBusinessName());
//        companyBusiness.setIsEnable(request.getIsEnable() != null ? request.getIsEnable() : companyBusiness.getIsEnable());
//        companyBusiness.setAreaActivity(request.getAreaActivity());
//        companyBusiness.setPhone(request.getPhone());
//        companyBusiness.setEmail(request.getEmail());
//        companyBusiness.setAddress(request.getAddress());
//        companyBusiness.setPostalCode(request.getPostalCode());
//        companyBusiness.setMobile(request.getMobile());
//        companyBusiness.setWebsite(request.getWebsite());
//        companyBusiness.setFax(request.getFax());
//
//        // Update company if changed
//        if (request.getCompanyId() != null && !request.getCompanyId().equals(companyBusiness.getCompanyId())) {
//            Company company = companyRepository.findById(request.getCompanyId())
//                    .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));
//            companyBusiness.setCompanyId(request.getCompanyId());
//            companyBusiness.setCompany(company);
//        }
//
//        CompanyBusiness updated = companyBusinessRepository.save(companyBusiness);
//        log.info("Company business updated with id: {}", updated.getCompanyBusinessId());
//        return mapToDTO(updated);
//    }
//
//    @Transactional
//    public void deleteCompanyBusiness(BigDecimal companyBusinessId) {
//        log.info("Deleting company business id: {}", companyBusinessId);
//        CompanyBusiness companyBusiness = companyBusinessRepository.findById(companyBusinessId)
//                .orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));
//        companyBusinessRepository.delete(companyBusiness);
//        log.info("Company business deleted with id: {}", companyBusinessId);
//    }

    @Transactional
    public CompanyResponseDTO createRealCompanyBusiness(RealCompanyBusinessDataRequest request, Long userId, BigDecimal companyId, MultipartFile businessLicense) {
        log.info("Creating Real company business with image for companyId: {}, userId: {}", companyId, userId);

        // Verify company exists
        Company company = companyRepository.findById(companyId).orElseThrow(() ->
                new AuthenticationException(ErrorCode.USER_NOT_FOUND));

        // Convert MultipartFile to Blob
        Blob businessLicenseBlob = null;
        if (businessLicense != null && !businessLicense.isEmpty()) {
            try {
                byte[] bytes = businessLicense.getBytes();
                businessLicenseBlob = new SerialBlob(bytes);
            } catch (Exception e) {
                log.error("Error converting image to BLOB", e);
                throw new AuthenticationException(ErrorCode.INVALID_REQUEST);
            }
        }
        GetAllWithdrawalConditionCustomersRequest allWithdrawalConditionCustomersRequest =
                new GetAllWithdrawalConditionCustomersRequest(request.getBankAccount());

        GetAllWithdrawalConditionCustomersResponse allWithdrawalConditionCustomers =
                parsianApiService.getAllWithdrawalConditionCustomers(allWithdrawalConditionCustomersRequest);

        // Map response to entities and save
        if (allWithdrawalConditionCustomers != null) {
            List<CompanySignature> companySignatures = allWithdrawalConditionCustomers.toEntities(companyId, company);

            // Save or merge company signatures based on COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
            if (!companySignatures.isEmpty()) {
                company.setSignatureIsComplete(BigDecimal.ONE);
                List<CompanySignature> toSave = new ArrayList<>();

                for (CompanySignature signature : companySignatures) {
                    // Check if record exists with same COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
                    CompanySignature existing = companySignatureRepository
                            .findByCompanyIdAndConditionIdAndNationalCode(
                                    signature.getCompanyId(),
                                    signature.getConditionId(),
                                    signature.getNationalCode()
                            );

                    if (existing != null) {
                        // Merge: update existing record
                        existing.setCif(signature.getCif());
                        existing.setClientName(signature.getClientName());
                        existing.setStatus(signature.getStatus());
                        existing.setPlace(signature.getPlace());
                        existing.setSignNeedNo(signature.getSignNeedNo());
                        existing.setStamp(signature.getStamp());
                        toSave.add(existing);
                        log.debug("Merging existing signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    } else {
                        // New record: add to save list
                        toSave.add(signature);
                        log.debug("Adding new signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    }
                }

                if (!toSave.isEmpty()) {
                    companySignatureRepository.saveAll(toSave);
                    log.info("Saved/merged {} company signatures for companyId: {}", toSave.size(), companyId);
                }

                // If nationalCode matches company's NATIONAL_ID, get the clientTitle (required)
                if (company.getNationalId() != null) {
                    CompanySignature matchingSignature = companySignatures.stream()
                            .filter(signature -> company.getNationalId().equals(signature.getNationalCode()))
                            .findFirst()
                            .orElseThrow(() -> new BaseException(
                                    "صاحب امضای متناظر با کد ملی  یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                                    fmt("createRealCompanyBusiness nationalId=%s companyId=%s", company.getNationalId(), companyId)));
                    String clientTitle = matchingSignature.getClientName();
                    company.setName(clientTitle);


                    GetCustomerInfoResponseDTO customerInfo =
                            parsianApiService.getCustomerInfo(new CifDTO(String.valueOf(matchingSignature.getCif())));


                    //TODO not parsian bank customer
//                    if (request.getIsBankCustomer()) {
                    ConvertDepositNumberToIbanDto buildConvertDeposit = ConvertDepositNumberToIbanDto.builder()
                            .depositNumber(request.getBankAccount())
                            .build();
                    ConvertDepositNumberToIbanResponseDto convertDepositNumberToIbanResponseDto
                            = parsianApiService.getconvertDepositNumberToIban(buildConvertDeposit);

//                    } else {
//
//                    }

                    CompanyAccounts findByCompanyAccount = companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(companyId, BigDecimal.ONE, BigDecimal.ONE);

                    if (findByCompanyAccount != null) {
                        findByCompanyAccount.setIsPrimary(BigDecimal.ZERO);
                        findByCompanyAccount.setStatus(BigDecimal.ZERO);
                        companyAccountsRepository.saveAndFlush(findByCompanyAccount);
                    }

                    CompanyAccounts buildCompanyAccounts = CompanyAccounts.builder()
                            .accountNumber(request.getBankAccount())
                            .iban(convertDepositNumberToIbanResponseDto.getIban())
                            .cif(matchingSignature.getCif())
                            .name(customerInfo.getName())
                            .company(company)
                            .status(BigDecimal.ONE)
                            .isPrimary(BigDecimal.ONE)
                            .shahabCode(customerInfo.getShahabcode())
                            .build();

                    CompanyAccounts companyAccounts
                            = companyAccountsRepository.saveAndFlush(buildCompanyAccounts);

                    log.info("Found matching signature for companyId: {} with nationalId: {}, clientTitle: {}",
                            companyId, company.getNationalId(), clientTitle);
                }
            }
        }


        company.setAddress(request.getAddress());
        company.setPostalCode(request.getPostalCode());
        company.setEmail(request.getEmail());
        company.setPhone(request.getPhone());
        company.setCustomeName(request.getBusinessName());
        company.setWebsite(request.getWebsite());
        company.setFax(request.getFax());
        company.setBussinessIsComplete(BigDecimal.ONE);
        company.setBankIsComplete(BigDecimal.ONE);
        company.setAreaAtivity(request.getAreaActivity());
        company.setIsBankCustomer(request.getIsBankCustomer() == true ? BigDecimal.ONE : BigDecimal.ZERO);


        Company companyReference = entityManager.getReference(Company.class, companyId);

        saveOrUpdateCompanyDocument(companyId, companyReference, REAL_BUSINESS_LICENSE_DOC_TYPE, businessLicenseBlob);

        Company saved = companyRepository.saveAndFlush(company);


        log.info("Company business created with id: {}", saved.getCompanyId());
        return mapToUserResponseDTO(saved);
    }


    @Transactional
    public CompanyResponseDTO createLegalCompanyBusiness(LegalCompanyBusinessDataRequest request, Long userId, BigDecimal companyId, MultipartFile businessLicense) {
        log.info("Creating Legal company business with image for companyId: {}, userId: {}", companyId, userId);

        // Verify company exists
        Company company = companyRepository.findById(companyId).orElseThrow(() -> new AuthenticationException(ErrorCode.USER_NOT_FOUND));

        // Convert MultipartFile to Blob
        Blob businessLicenseBlob = null;
        if (businessLicense != null && !businessLicense.isEmpty()) {
            try {
                byte[] bytes = businessLicense.getBytes();
                businessLicenseBlob = new SerialBlob(bytes);
            } catch (Exception e) {
                log.error("Error converting image to BLOB", e);
                throw new AuthenticationException(ErrorCode.INVALID_REQUEST);
            }
        }

        GetAllWithdrawalConditionCustomersRequest allWithdrawalConditionCustomersRequest =
                new GetAllWithdrawalConditionCustomersRequest(request.getBankAccount());

        GetAllWithdrawalConditionCustomersResponse allWithdrawalConditionCustomers =
                parsianApiService.getAllWithdrawalConditionCustomers(allWithdrawalConditionCustomersRequest);


        if (allWithdrawalConditionCustomers != null) {
            List<CompanySignature> companySignatures = allWithdrawalConditionCustomers.toEntities(companyId, company);

            // Save or merge company signatures based on COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
            if (!companySignatures.isEmpty()) {
                company.setSignatureIsComplete(BigDecimal.ONE);
                List<CompanySignature> toSave = new ArrayList<>();

                for (CompanySignature signature : companySignatures) {
                    // Check if record exists with same COMPANY_ID, CONDITION_ID, and NATIONAL_CODE
                    CompanySignature existing = companySignatureRepository
                            .findByCompanyIdAndConditionIdAndNationalCode(
                                    signature.getCompanyId(),
                                    signature.getConditionId(),
                                    signature.getNationalCode()
                            );

                    if (existing != null) {
                        // Merge: update existing record
                        existing.setCif(signature.getCif());
                        existing.setClientName(signature.getClientName());
                        existing.setStatus(signature.getStatus());
                        existing.setPlace(signature.getPlace());
                        existing.setSignNeedNo(signature.getSignNeedNo());
                        existing.setStamp(signature.getStamp());
                        toSave.add(existing);
                        log.debug("Merging existing signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    } else {
                        // New record: add to save list
                        toSave.add(signature);
                        log.debug("Adding new signature for companyId: {}, conditionId: {}, nationalCode: {}",
                                signature.getCompanyId(), signature.getConditionId(), signature.getNationalCode());
                    }
                }

                if (!toSave.isEmpty()) {
                    companySignatureRepository.saveAll(toSave);
                    log.info("Saved/merged {} company signatures for companyId: {}", toSave.size(), companyId);
                }

                // If nationalCode matches company's NATIONAL_ID, get the clientTitle (required)
                if (company.getNationalId() != null) {
                    CompanySignature matchingSignature = companySignatures.stream()
                            .filter(signature -> company.getNationalId().equals(signature.getNationalCode()))
                            .findFirst()
                            .orElseThrow(() -> new BaseException(
                                    "صاحب امضای متناظر با شناسه ملی یافت نشد", ErrorCode.INVALID_REQUEST.getCode(),
                                    fmt("createLegalCompanyBusiness nationalId=%s companyId=%s", company.getNationalId(), companyId)));
                    String clientTitle = matchingSignature.getClientName();
                    company.setName(clientTitle);


                    GetCustomerInfoResponseDTO customerInfo =
                            parsianApiService.getCustomerInfo(new CifDTO(String.valueOf(matchingSignature.getCif())));

                    //TODO not parsian bank customer

                    //  if (request.getIsBankCustomer()) {
                    ConvertDepositNumberToIbanDto buildConvertDeposit = ConvertDepositNumberToIbanDto.builder()
                            .depositNumber(request.getBankAccount())
                            .build();
                    ConvertDepositNumberToIbanResponseDto convertDepositNumberToIbanResponseDto
                            = parsianApiService.getconvertDepositNumberToIban(buildConvertDeposit);

//                    } else {
//
//                    }

                    CompanyAccounts findByCompanyAccount = companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(companyId, BigDecimal.ONE, BigDecimal.ONE);

                    if (findByCompanyAccount != null) {
                        findByCompanyAccount.setIsPrimary(BigDecimal.ZERO);
                        findByCompanyAccount.setStatus(BigDecimal.ZERO);
                        companyAccountsRepository.saveAndFlush(findByCompanyAccount);
                    }
                    CompanyAccounts buildCompanyAccounts = CompanyAccounts.builder()
                            .accountNumber(request.getBankAccount())
                            .iban(convertDepositNumberToIbanResponseDto.getIban())
                            .cif(matchingSignature.getCif())
                            .name(customerInfo.getName())
                            .company(company)
                            .companyId(companyId)
                            .status(BigDecimal.ONE)
                            .isPrimary(BigDecimal.ONE)
                            .shahabCode(customerInfo.getShahabcode())
                            .build();

                    CompanyAccounts companyAccounts
                            = companyAccountsRepository.saveAndFlush(buildCompanyAccounts);


                    log.info("Found matching signature for companyId: {} with nationalId: {}, clientTitle: {}",
                            companyId, company.getNationalId(), clientTitle);
                }
            }
        }


        company.setBirthCityCode(request.getCityCode());
        company.setRegistrationCityCode(request.getCityCode());
        company.setRegistrationCityCode(request.getCityCode());
        company.setAddress(request.getAddress());
        company.setPostalCode(request.getPostalCode());
        company.setEmail(request.getEmail());
        company.setPhone(request.getPhone());
        company.setCustomeName(request.getBusinessName());
        company.setWebsite(request.getWebsite());
        company.setFax(request.getFax());
        company.setBussinessIsComplete(BigDecimal.ONE);
        company.setBankIsComplete(BigDecimal.ONE);
        company.setAreaAtivity(request.getAreaActivity());
        company.setRegisterId(request.getRegisterNo());
        company.setBirthdate(request.getBirthDate());
        company.setRegistrationDate(request.getBirthDate());

        company.setIsBankCustomer(request.getIsBankCustomer() == true ? BigDecimal.ONE : BigDecimal.ZERO);


        Company companyReference = entityManager.getReference(Company.class, companyId);

        saveOrUpdateCompanyDocument(companyId, companyReference, LEGAL_OFFICIAL_NEWSPAPER_DOC_TYPE, businessLicenseBlob);

        Company saved = companyRepository.saveAndFlush(company);


        log.info("Company business created with id: {}", saved.getCompanyId());
        return mapToUserResponseDTO(saved);
    }

    @Transactional(readOnly = true)
    public RealCompanyBusinessDataResponse getRealCompanyBusinessData(BigDecimal companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getRealCompanyBusinessData companyId=%s", companyId)));

        if (company.getCompanyType() != CompanyType.REAL) {
            throw new BaseException("نوع شرکت با درخواست مطابقت ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getRealCompanyBusinessData companyId=%s type=%s", companyId, company.getCompanyType()));
        }

        return RealCompanyBusinessDataResponse.builder()
                .businessName(company.getCustomeName())
                .bankAccount(resolveBankAccount(company, companyId))
                .phone(company.getPhone())
                .email(company.getEmail())
                .address(company.getAddress())
                .postalCode(company.getPostalCode())
                .website(company.getWebsite())
                .fax(company.getFax())
                .isBankCustomer(resolveIsBankCustomer(company))
                .businessLicenseBase64(findDocumentBase64(companyId, REAL_BUSINESS_LICENSE_DOC_TYPE))
                .areaActivity(company.getAreaAtivity())
                .build();
    }

    @Transactional(readOnly = true)
    public LegalCompanyBusinessDataResponse getLegalCompanyBusinessData(BigDecimal companyId) {
        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getLegalCompanyBusinessData companyId=%s", companyId)));

        if (company.getCompanyType() != CompanyType.LEGAL) {
            throw new BaseException("نوع شرکت با درخواست مطابقت ندارد", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("getLegalCompanyBusinessData companyId=%s type=%s", companyId, company.getCompanyType()));
        }

        String birthDate = company.getBirthdate();
        if (birthDate == null || birthDate.isBlank()) {
            birthDate = company.getRegistrationDate();
        }

        BigDecimal cityCode = company.getRegistrationCityCode();
        if (cityCode == null) {
            cityCode = company.getBirthCityCode();
        }

        return LegalCompanyBusinessDataResponse.builder()
                .businessName(company.getCustomeName())
                .bankAccount(resolveBankAccount(company, companyId))
                .phone(company.getPhone())
                .registerNo(company.getRegisterId())
                .email(company.getEmail())
                .address(company.getAddress())
                .postalCode(company.getPostalCode())
                .website(company.getWebsite())
                .fax(company.getFax())
                .cityCode(cityCode)
                .birthDate(birthDate)
                .isBankCustomer(resolveIsBankCustomer(company))
                .officialNewspaperBase64(findDocumentBase64(companyId, LEGAL_OFFICIAL_NEWSPAPER_DOC_TYPE))
                .areaActivity(company.getAreaAtivity())
                .build();
    }

    private void saveOrUpdateCompanyDocument(BigDecimal companyId, Company companyReference,
                                             BigDecimal documentType, Blob documentBlob) {
        if (documentBlob == null) {
            return;
        }

        Optional<CompanyDocuments> existingOpt = companyDocumentsRepository
                .findByCompanyIdAndCompanyDocumentsType(companyId, documentType);

        if (existingOpt.isPresent()) {
            CompanyDocuments existing = existingOpt.get();
            existing.setDocuments(documentBlob);
            existing.setStatus(BigDecimal.ONE);
            companyDocumentsRepository.save(existing);
            log.debug("Updated company document type {} for companyId: {}", documentType, companyId);
            return;
        }

        CompanyDocuments newDocument = CompanyDocuments.builder()
                .companyDocumentsType(documentType)
                .documents(documentBlob)
                .status(BigDecimal.ONE)
                .companyId(companyId)
                .company(companyReference)
                .build();
        companyDocumentsRepository.save(newDocument);
        log.debug("Inserted company document type {} for companyId: {}", documentType, companyId);
    }

    private Boolean resolveIsBankCustomer(Company company) {
        if (company.getIsBankCustomer() == null) {
            return null;
        }
        return company.getIsBankCustomer().compareTo(BigDecimal.ONE) == 0;
    }

    private String resolveBankAccount(Company company, BigDecimal companyId) {
        CompanyAccounts primary = companyAccountsRepository.findByCompanyIdAndStatusAndIsPrimary(
                companyId, BigDecimal.ONE, BigDecimal.ONE);
        if (primary == null) {
            return null;
        }
        Boolean isBankCustomer = resolveIsBankCustomer(company);
        if (Boolean.FALSE.equals(isBankCustomer)) {
            return primary.getAccountNumber();
        }
        return primary.getAccountNumber();
    }

    private String findDocumentBase64(BigDecimal companyId, BigDecimal documentType) {
        return companyDocumentsRepository.findByCompanyId(companyId).stream()
                .filter(d -> documentType.equals(d.getCompanyDocumentsType()))
                .findFirst()
                .map(d -> blobToBase64(d.getDocuments()))
                .orElse(null);
    }

    private String blobToBase64(Blob blob) {
        if (blob == null) {
            return null;
        }
        try {
            long length = blob.length();
            if (length <= 0 || length > Integer.MAX_VALUE) {
                return null;
            }
            byte[] bytes = blob.getBytes(1, (int) length);
            return Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.warn("Could not convert document blob to base64", e);
            return null;
        }
    }

//    private CompanyBusinessDTO mapToDTO(CompanyBusiness companyBusiness) {
//        return CompanyBusinessDTO.builder()
//                .businessName(companyBusiness.getBusinessName())
//                .isEnable(companyBusiness.getIsEnable())
//                .createDate(companyBusiness.getCreateDate())
//                .modifyDate(companyBusiness.getModifyDate())
//                .areaActivity(companyBusiness.getAreaActivity())
//                .phone(companyBusiness.getPhone())
//                .email(companyBusiness.getEmail())
//                .address(companyBusiness.getAddress())
//                .postalCode(companyBusiness.getPostalCode())
//                .mobile(companyBusiness.getMobile())
//                .website(companyBusiness.getWebsite())
//                .fax(companyBusiness.getFax())
//                .build();
//    }

    private CompanyResponseDTO mapToUserResponseDTO(Company company) {
        return CompanyResponseDTO.builder()
                .companyName(company.getName())
                .companyCustomeName(company.getCustomeName())
                .companyId(company.getCompanyId())
                .bussinessIsComplete(company.getBussinessIsComplete())
                .bankIsComplete(company.getBankIsComplete())
                .signatureIsComplete(company.getSignatureIsComplete())
                .build();
    }

}

