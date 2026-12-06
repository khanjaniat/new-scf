package caspco.ir.scf.service;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.CompanySignature;
import caspco.ir.scf.model.User;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.CompanySignatureRepository;
import caspco.ir.scf.repository.UserRepository;
import caspco.ir.scf.service.api.ParsianApiService;
import caspco.ir.scf.util.LoggingUtil;
import caspco.ir.scf.util.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class RegistrationService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;
    private final DigitalSignatureApiService digitalSignatureApiService;

    private final ParsianApiService parsianApiService;
    private final CaptchaService captchaService;
    private final CompanySignatureRepository companySignatureRepository;
    private final AuthenticationService authenticationService;
    private final CivilRegistryInquiryCacheService civilRegistryInquiryCacheService;

//    private final DigitalSignatureProperties digitalSignatureProperties;


    private static final String CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
                    "abcdefghijklmnopqrstuvwxyz" +
                    "0123456789" +
                    "@#$&!";


    @Transactional
    public SendOtpResponse requestRegistration(RegistrationOtpRequest request) {
        log.info("Registration OTP request  Mobile: {}  NationalCode: {}", request.getMobile(),
                request.getNationalCode());

        try {
            // Validate captcha first
            if (!captchaService.validateCaptcha(request.getCaptchaId(), request.getCaptchaAnswer())) {
//                log.warn("Invalid captcha for registration request, mobile: {}", request.getMobile());
//                throw new AuthenticationException(ErrorCode.INVALID_CAPTCHA);

                throw new BaseException(INVALID_CAPTCHA.getMessage(), INVALID_CAPTCHA.getCode(),
                        fmt("Invalid captcha for registration request mobile=%s nationalCode=%s",
                                request.getMobile(), request.getNationalCode()));
            }

            //TODO

            // Check if mobile already exists
//            if (companyRepository.existsByNationalId(request.getNationalId())) {
//                log.warn("Registration OTP request failed  Mobile: {}  Reason: getNationalId already registered", request.getNationalId());
//                throw new AuthenticationException(ErrorCode.NATIONAL_ID_ALREADY_EXISTS);
//            }

            // Check if mobile already exists
//            if (userRepository.existsByMobile(request.getMobile())) {
//                log.warn("Registration OTP request failed  Mobile: {}  Reason: Mobile already registered", request.getMobile());
//                throw new AuthenticationException(ErrorCode.MOBILE_ALREADY_EXISTS);
//            }

//             Check if company with this national ID already exists
            if (companyRepository.existsByNationalId(request.getNationalId())) {
                log.warn("Registration OTP request failed NationalCode: {}  Reason: Company already exists",
                        request.getNationalCode());

                throw new BaseException(ErrorCode.COMPANY_ALREADY_EXISTS.getMessage(),
                        ErrorCode.COMPANY_ALREADY_EXISTS.getCode());
            }


            //TODO in release active
            //check if hoghighi only allow user acess to registe
            if (!request.getNationalId().equals(request.getNationalCode()) && request.getNationalId().length() == 11) {
                InquiryTopManagerRequest inquiryTopManagerRequestbuild = InquiryTopManagerRequest.builder()
                        .passWord("ParsianBank.Service")
                        .userName("ParsianBank.Service")
                        .theCCompany(
                                InquiryTopManagerRequest.TheCCompany.builder().nationalCode(
                                        request.getNationalId()).build()
                        )
                        .build();


                InquiryTopManagerResponse inquiryTopManagerResponse =
                        parsianApiService.inquiryTopManagerBlock(inquiryTopManagerRequestbuild);
                if (inquiryTopManagerResponse.getStatus().getStatusCode() == 200 &&
                        inquiryTopManagerResponse.getResult().getStatus().getStatusCode() == 200 &&
                        inquiryTopManagerResponse.getResult().getData().getResult().getSuccessful()) {

                    validateNationalCodeAmongCompanyMembers(
                            inquiryTopManagerResponse, request.getNationalCode(), request.getNationalId());

                } else {
                    throw new BaseException("خطا در دریافت لیست صاحب مشتری حقوقی", INVALID_DATEA_ERROR.getCode(),
                            fmt("requestRegistration inquiryTopManagerBlock NationalId=%s",
                                    request.getNationalId()));
                }
            }


            ServiceIDMatching serviceIDMatching =
                    new ServiceIDMatching(request.getMobile(), 2, 0,
                            request.getNationalCode()
                    );


            ServiceIDMatchingResponse validateShahkar = parsianApiService.getValidateShahkar(serviceIDMatching);

            if (validateShahkar.getResponse() != 200) {
                throw new BaseException(SHAHKAR_ERROR.getMessage(), SHAHKAR_ERROR.getCode(),
                        fmt("requestRegistration shahkarResponse=%s mobile=%s nationalCode=%s",
                                validateShahkar.getResponse(), request.getMobile(), request.getNationalCode()));
            }


            SendOtp sendOtp = new SendOtp(request.getMobile());

            SendOtpResponse sendOtpResponse = parsianApiService.sendOtp(sendOtp);

            if (sendOtpResponse.getServiceStatus() != 0) {
                throw new BaseException(SENDOTP_ERROR.getMessage(), SENDOTP_ERROR.getCode(),
                        fmt("requestRegistration sendOtp serviceStatus=%s mobile=%s",
                                sendOtpResponse.getServiceStatus(), request.getMobile()));
            }


            return sendOtpResponse;
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(),
                    "requestRegistrationOtp", ex, request.getMobile(), request.getNationalCode());
            throw ex;
        }
    }


    @Transactional
    public LoginResponse requestRegistrationComplete(ValidateRegistrationOtpRequest request) {
        log.info("Registration OTP request  Mobile: {}  NationalCode: {}", request.getMobile(), request.getNationalCode());

        try {
            validateData(request);

            //TODO
            // Check if mobile already exists
//            if (companyRepository.existsByNationalId(request.getNationalId())) {
//                log.warn("Registration OTP request failed  Mobile: {}  Reason: Mobile already registered", request.getMobile());
//                throw new AuthenticationException(ErrorCode.MOBILE_ALREADY_EXISTS);
//            }
//
//            // Check if mobile already exists
//            if (userRepository.existsByMobile(request.getMobile())) {
//                log.error("Registration OTP request failed  Mobile: {}  Reason: Mobile already registered", request.getMobile());
//                throw new AuthenticationException(ErrorCode.MOBILE_ALREADY_EXISTS);
//            }
//
//            // Check if company with this national ID already exists
            if (companyRepository.existsByNationalId(request.getNationalId())) {
                log.warn("Registration OTP request failed NationalCode: {}  Reason: Company already exists",
                        request.getNationalCode());

                throw new BaseException(ErrorCode.COMPANY_ALREADY_EXISTS.getMessage(),
                        ErrorCode.COMPANY_ALREADY_EXISTS.getCode());
            }


            ValidateOtp validateOtp = new ValidateOtp(request.getMobile(),
                    request.getChallengeKey(),
                    request.getOtp());

            ValidateOtpResponse validateOtpResponse = parsianApiService.validatOtp(validateOtp);

            if (!validateOtpResponse.isResult()) {
                throw new BaseException(VALIDATEOTP_ERROR.getMessage(), VALIDATEOTP_ERROR.getCode(),
                        fmt("requestRegistrationComplete validateOtp mobile=%s", request.getMobile()));
            }

            // Create new  company
            Company company = Company.builder()
                    .companyType(request.getCompanyType())
                    .nationalId(request.getNationalId())
                    .status(CompanyStatus.ACTIVE.getDbValue()).build();


            Company saveCompany = companyRepository.saveAndFlush(company);


            // Create new  user record for company
            User registrationUser = User.builder()
                    .mobile(request.getMobile())
                    .username(request.getMobile())
                    .nationalCode(request.getNationalCode())
                    .company(saveCompany)
                    .isActive(BigDecimal.ONE)
                    .isLocked(BigDecimal.ZERO)
                    .passwordAlgo("BCrypt")
                    .failedAttempts(BigDecimal.ZERO)
                    .creatDate(LocalDateTime.now())
                    .isSignature(BigDecimal.ONE)
                    .roleId(BigDecimal.valueOf(3L))
                    .passwordHash(generatePassword(10))
                    .isComplete(new BigDecimal(0))
                    .activeMenu(new BigDecimal(0))
                    .forceChangePassword(new BigDecimal(0))
                    .companyId(saveCompany.getCompanyId())
                    .build();


            User saveUser = userRepository.saveAndFlush(registrationUser);

//            return mapToUserResponseDTO(saveUser);
            return authenticationService.generateTokenResponse(saveUser);

        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(), "requestRegistrationOtp", ex, request.getMobile(), request.getNationalCode());
            throw ex;
        }
    }


    private void validateData(ValidateRegistrationOtpRequest request) {
        if (request.getCompanyType() == CompanyType.LEGAL) {
            if (request.getNationalId().length() != 11) {
                throw new BaseException(INVALID_NATIONALID_ERROR.getMessage(), INVALID_NATIONALID_ERROR.getCode(),
                        fmt("validateData LEGAL nationalIdLen=%s", request.getNationalId().length()));
            }
        } else {
            if (request.getNationalId().length() != 10) {
                throw new BaseException(INVALID_NATIONALCODE_ERROR.getMessage(), INVALID_NATIONALCODE_ERROR.getCode(),
                        fmt("validateData REAL nationalIdLen=%s", request.getNationalId().length()));
            } else if (!request.getNationalId().equals(request.getNationalCode())) {
                throw new BaseException(INVALID_REAL_CUSTOMER_ERROR.getMessage(), INVALID_REAL_CUSTOMER_ERROR.getCode(),
                        fmt("validateData nationalId mismatch nationalCode=%s", request.getNationalCode()));


            }
        }

    }

    private String generatePassword(int length) {
        SecureRandom random = new SecureRandom();
        StringBuilder password = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            password.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return passwordEncoder.encode(password.toString());
    }


    public CivilRegisterResponseDTO inquiryCivilRegistry(CivilRegistryInquiryRequest request, Long userId) {
        log.info("inquiryCivilRegistry  request userId: {}  birthDate: {}  NationalCode: {}",
                userId, request.getBirthDate(), request.getNationalCode());

        try {

            validateCivilRegistryNationalCode(request.getNationalCode(), userId);

            getEstelam3T getEstelam3T = new getEstelam3T(
                    new getEstelam3T.getEstelam3TInfo(
                            request.getBirthDate(),
                            request.getNationalCode()));


            GetEstelam3TResponse getEstelam3TResponse = parsianApiService.getInquiryCivilRegistry(getEstelam3T);


            if (!"200".equals(getEstelam3TResponse.getServiceStatus().getStatus())) {
                throw new BaseException(VALIDATECIVILREGISTERY_ERROR.getMessage(), VALIDATECIVILREGISTERY_ERROR.getCode(),
                        fmt("inquiryCivilRegistry serviceStatus=%s userId=%s nationalCode=%s",
                                getEstelam3TResponse.getServiceStatus().getStatus(), userId, request.getNationalCode()));
            }


            CivilRegisterResponseDTO civilRegisterResponseDTO = mapToCivilRegisterResponseDTO(getEstelam3TResponse);
            civilRegisterResponseDTO.setBirthDate(request.getBirthDate());

            civilRegistryInquiryCacheService.save(
                    userId, request.getNationalCode(), request.getBirthDate(), civilRegisterResponseDTO);

            return civilRegisterResponseDTO;
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(),
                    "requestRegistrationOtp", ex, request.getBirthDate(), request.getNationalCode());
            throw ex;
        }
    }

    public String inquiryPostCode(String postCode, Long userId) {
        log.info("inquiryPostCode  request userId: {}  postCode: {} ",
                userId, postCode);

        try {

            List<AddressStringByPostCode.PostcodeList> postcodeList = new ArrayList<>();
            postcodeList.add(new AddressStringByPostCode.PostcodeList(0, postCode));


            AddressStringByPostCode addressStringByPostCode
                    = new AddressStringByPostCode(0, true,
                    postcodeList
            );
            AddressStringByPostCodeResponse postCodeAddress = parsianApiService.getPostCode(addressStringByPostCode);


            if (postCodeAddress.getStatus().getStatusCode() != 200
                    && postCodeAddress.getResult().getStatus().getStatusCode() != 200
                    && postCodeAddress.getResult().getData().getResCode() != 0) {
                throw new BaseException(POST_ERROR.getMessage(), POST_ERROR.getCode(),
                        fmt("inquiryPostCode status=%s resultStatus=%s resCode=%s userId=%s postCode=%s",
                                postCodeAddress.getStatus().getStatusCode(),
                                postCodeAddress.getResult().getStatus().getStatusCode(),
                                postCodeAddress.getResult().getData().getResCode(),
                                userId, postCode));
            }

            return postCodeAddress.getData().get(0).getResult().getValue();
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(),
                    "inquiryPostCode", ex, postCode);
            throw ex;
        }
    }


    @Transactional
    public UserResponseDTO completeCivilRegistry(CivilRegistryCompelteRequest request, Long userId) {
        log.info("completeCivilRegistry  request userId: {}  birthDate: {}  NationalCode: {}",
                userId, request.getBirthDate(), request.getNationalCode());

        try {

            User user = userRepository.findById(BigDecimal.valueOf(userId))
                    .orElseThrow(() -> new BaseException(USER_NOT_FOUND.getMessage(), USER_NOT_FOUND.getCode(),
                            fmt("completeCivilRegistry userId=%s", userId)));

            validateCivilRegistryNationalCode(request.getNationalCode(), user);

            CivilRegisterResponseDTO verifiedInquiry = civilRegistryInquiryCacheService.getRequired(
                    userId, request.getNationalCode(), request.getBirthDate());
            validateCivilRegistryCompleteRequest(request, verifiedInquiry);

            user.setName(verifiedInquiry.getName());
            user.setFamily(verifiedInquiry.getFamily());
            user.setBirthDate(request.getBirthDate());
            user.setGender(BigDecimal.valueOf(verifiedInquiry.getGender()));
            user.setShenasnameNo(verifiedInquiry.getShenasnameNo());
            user.setShenasnameSeri(verifiedInquiry.getShenasnameSeri());
            user.setShenasnameSerial(verifiedInquiry.getShenasnameSerial());
            user.setIsComplete(BigDecimal.valueOf(1));
            user.setFatherName(verifiedInquiry.getFatherName());

            User saveUser = userRepository.saveAndFlush(user);

            //civilRegistryInquiryCacheService.remove(userId, request.getNationalCode(), request.getBirthDate());

            Company company = user.getCompany();


            //if read update birth date and city code
            if (company.getCompanyType().getDbValue() == 1) {
                company.setBirthCityCode(BigDecimal.valueOf(request.getBirthCityCode()));
                company.setRegistrationCityCode(BigDecimal.valueOf(request.getBirthRigisterCityCode()));

                company.setBirthdate(request.getBirthDate());
                company.setRegistrationDate(request.getBirthRegisterDate());

                companyRepository.save(company);
            }


            return mapToUserResponseDTO(saveUser);
        } catch (AuthenticationException ex) {
            LoggingUtil.logException(this.getClass().getSimpleName(),
                    "requestRegistrationOtp", ex, request.getBirthDate(), request.getNationalCode());
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public CivilRegistryCompleteResponse getCivilRegistryCompleteData(Long userId) {
        User user = userRepository.findById(BigDecimal.valueOf(userId))
                .orElseThrow(() -> new BaseException(USER_NOT_FOUND.getMessage(), USER_NOT_FOUND.getCode(),
                        fmt("getCivilRegistryCompleteData userId=%s", userId)));

        String birthDate = user.getBirthDate();
        int birthCityCode = 0;
        int birthRegisterCityCode = 0;
        String birthRegisterDate = null;

        Company company = user.getCompany();
        if (company != null && company.getCompanyType() != null
                && company.getCompanyType().getDbValue() == CompanyType.REAL.getDbValue()) {
            birthCityCode = toInt(company.getBirthCityCode());
            birthRegisterCityCode = toInt(company.getRegistrationCityCode());
            birthRegisterDate = company.getRegistrationDate();
            if (birthDate == null || birthDate.isBlank()) {
                birthDate = company.getBirthdate();
            }
        }

        return CivilRegistryCompleteResponse.builder()
                .nationalCode(user.getNationalCode())
                .birthDate(birthDate)
                .name(user.getName())
                .family(user.getFamily())
                .shenasnameSeri(user.getShenasnameSeri())
                .shenasnameNo(user.getShenasnameNo())
                .shenasnameSerial(user.getShenasnameSerial())
                .gender(user.getGender() != null ? user.getGender().intValue() : 0)
                .birthCityCode(birthCityCode)
                .birthRigisterCityCode(birthRegisterCityCode)
                .birthRegisterDate(birthRegisterDate)
                .fatherName(user.getFatherName())
                .build();
    }

    private static int toInt(BigDecimal value) {
        return value != null ? value.intValue() : 0;
    }


    @Transactional
    public CompleteSignatureResponseDTO CompleteSignature(CompleteSignatureDTO request, BigDecimal companyId, BigDecimal userId) {
        log.info("CompleteSignature companyId: {} userId: {} nationalCode: {}",
                companyId, userId, request.getNationalCode());

//        User user = userRepository.findById(userId)
//                .orElseThrow(() -> new BaseException(USER_NOT_FOUND.getMessage(), USER_NOT_FOUND.getCode()));
//
//        if (user.getCompanyId() == null || user.getCompanyId().compareTo(companyId) != 0) {
//            throw new BaseException(FORBIDDEN.getMessage(), FORBIDDEN.getCode());
//        }
//        if (user.getNationalCode() == null || !user.getNationalCode().equals(request.getNationalCode())) {
//            throw new BaseException(INVALID_NATIONALCODE_ERROR.getMessage(), INVALID_NATIONALCODE_ERROR.getCode());
//        }

        List<CompanySignature> signatures =
                companySignatureRepository.findByCompanyIdAndNationalCode(companyId, request.getNationalCode());
        if (signatures == null || signatures.isEmpty()) {
            throw new BaseException(
                    COMPANY_SIGNATURE_NOT_FOUND.getMessage(),
                    COMPANY_SIGNATURE_NOT_FOUND.getCode(),
                    fmt("CompleteSignature companyId=%s userId=%s nationalCode=%s",
                            companyId, userId, request.getNationalCode()));
        }

        for (CompanySignature signature : signatures) {
            signature.setMobile(request.getMobile());
            signature.setPostalcode(request.getPostalCode());
            signature.setNationalCodeSerial(request.getNationalCodeSerial());
            signature.setBirthDate(request.getBirthDate());
            signature.setName(request.getName());
            signature.setFamily(request.getFamily());
            signature.setIscomplete(1);
        }
        companySignatureRepository.saveAll(signatures);

        log.error("CompleteSignature updated {} signature row(s) for companyId: {} nationalCode: {}",
                signatures.size(), companyId, request.getNationalCode());


        String birthDate = request.getBirthDate().substring(0, 4) + "/" +
                request.getBirthDate().substring(4, 6) + "/" +
                request.getBirthDate().substring(6, 8);

        DigitalSignatureRegister digitalSignatureRegister =
                new DigitalSignatureRegister(request.getMobile(), request.getNationalCode(), request.getPostalCode(),
                        request.getNationalCodeSerial(), birthDate, request.getName(), request.getFamily(), request.getPostalCode());


        DigitalSignatureCheckUserResponse checkUser = digitalSignatureApiService.getCheckUser(digitalSignatureRegister);

        if (!checkUser.getSuccess()) {
            throw new BaseException(
                    checkUser.getErrors(),
                    DIGITAL_SIGNAUTER_CHECKUSER_ERROR.getCode(),
                    fmt("CompleteSignature getCheckUser nationalCode=%s companyId=%s", request.getNationalCode(), companyId));
        }


        DigitalSignatureValidateTokenResponse validateToken = digitalSignatureApiService.getValidateToken(checkUser.getData().getToken(),
                request.getNationalCode(), request.getNationalCode(), false);


        if (!validateToken.getSuccess()) {
            throw new BaseException(
                    validateToken.getErrors(),
                    DIGITAL_SIGNAUTER_CHECKUSER_ERROR.getCode(),
                    fmt("CompleteSignature getValidateToken nationalCode=%s companyId=%s", request.getNationalCode(), companyId));
        }


        return CompleteSignatureResponseDTO.builder()
                .crsIsValid(checkUser.getData().getCustomer().getCsrIssue() == 1 ? true : false)
                .nationalcode(request.getNationalCode())
                .mobileno(request.getMobile())
                .redirectUrl(validateToken.getData().getUrl())
                .build();


    }


    private void validateNationalCodeAmongCompanyMembers(
            InquiryTopManagerResponse response, String nationalCode, String companyNationalId) {
        if (response.getResult() == null
                || response.getResult().getData() == null
                || response.getResult().getData().getTheCCompany() == null) {
            throw new BaseException("خطا در دریافت لیست اعضای شرکت", INVALID_DATEA_ERROR.getCode(),
                    fmt("inquiryTopManager missing company data companyNationalId=%s", companyNationalId));
        }

        List<InquiryTopManagerResponse.TheCCompanyPerson> personList =
                response.getResult().getData().getTheCCompany().getTheCCompanyPersonList();

        if (personList == null || personList.isEmpty()) {
            throw new BaseException(COMPANY_SIGNATURE_NOT_FOUND.getMessage(), COMPANY_SIGNATURE_NOT_FOUND.getCode(),
                    fmt("inquiryTopManager empty person list companyNationalId=%s nationalCode=%s",
                            companyNationalId, nationalCode));
        }

        boolean memberFound = personList.stream()
                .filter(person -> person != null && person.getNationalityCode() != null)
                .anyMatch(person -> nationalCode.equals(person.getNationalityCode().trim()));

        if (!memberFound) {
            throw new BaseException(COMPANY_SIGNATURE_NOT_FOUND.getMessage(), COMPANY_SIGNATURE_NOT_FOUND.getCode(),
                    fmt("inquiryTopManager nationalCode not in member list companyNationalId=%s nationalCode=%s",
                            companyNationalId, nationalCode));
        }
    }

    private void validateCivilRegistryNationalCode(String nationalCode, Long userId) {
        User user = userRepository.findById(BigDecimal.valueOf(userId))
                .orElseThrow(() -> new BaseException(USER_NOT_FOUND.getMessage(), USER_NOT_FOUND.getCode(),
                        fmt("validateCivilRegistryNationalCode userId=%s", userId)));
        validateCivilRegistryNationalCode(nationalCode, user);
    }

    private void validateCivilRegistryNationalCode(String nationalCode, User user) {
        if (user.getNationalCode() == null || !user.getNationalCode().equals(nationalCode)) {
            throw new BaseException(INVALID_NATIONALCODE_ERROR.getMessage(), INVALID_NATIONALCODE_ERROR.getCode(),
                    fmt("civilRegistry nationalCode mismatch userId=%s requestNationalCode=%s userNationalCode=%s",
                            user.getUserId(), nationalCode, user.getNationalCode()));
        }
    }

    private void validateCivilRegistryCompleteRequest(
            CivilRegistryCompelteRequest request, CivilRegisterResponseDTO verifiedInquiry) {
        if (!equalsNormalized(request.getName(), verifiedInquiry.getName())
                || !equalsNormalized(request.getFamily(), verifiedInquiry.getFamily())
                || !equalsNormalized(request.getFatherName(), verifiedInquiry.getFatherName())
                || !equalsNormalized(request.getShenasnameNo(), verifiedInquiry.getShenasnameNo())
                || !equalsNormalized(request.getShenasnameSeri(), verifiedInquiry.getShenasnameSeri())
                || !equalsNormalized(request.getShenasnameSerial(), verifiedInquiry.getShenasnameSerial())
                || !equalsNormalized(request.getBirthDate(), verifiedInquiry.getBirthDate())
                || request.getGender() != verifiedInquiry.getGender()) {
            throw new BaseException(VALIDATECIVILREGISTERY_ERROR.getMessage(), VALIDATECIVILREGISTERY_ERROR.getCode(),
                    fmt("completeCivilRegistry dataMismatch userIdNationalCode=%s birthDate=%s",
                            request.getNationalCode(), request.getBirthDate()));
        }
    }

    private static boolean equalsNormalized(String left, String right) {
        return normalize(left).equals(normalize(right));
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim();
    }

    private CivilRegisterResponseDTO mapToCivilRegisterResponseDTO(GetEstelam3TResponse getEstelam3TResponse) {

        GetEstelam3TResponse.Estelam3TPersonInfoResult result = getEstelam3TResponse.getEstelam3TPersonInfoResult().get(0);


        return CivilRegisterResponseDTO.builder()
                .name(new String(Base64.getDecoder().decode(result.getName()),
                        StandardCharsets.UTF_8))
                .family(new String(Base64.getDecoder().decode(result.getFamily()),
                        StandardCharsets.UTF_8))
                .birthDate(String.valueOf(result.getBirthDate()))
                .fatherName(new String(Base64.getDecoder().decode(result.getFatherName()),
                        StandardCharsets.UTF_8))
                .gender(result.getGender())
                .deathStatus(result.getDeathStatus())
                .shenasnameNo(String.valueOf(result.getShenasnameNo()))
                .shenasnameSeri(
                        new String(Base64.getDecoder().decode(result.getShenasnameSeri()),
                                StandardCharsets.UTF_8)
                )
                .shenasnameSerial(String.valueOf(result.getShenasnameSerial()))
                .build();
    }


    private UserResponseDTO mapToUserResponseDTO(User user) {
        return UserResponseDTO.builder()
                .name(user.getName())
                .family(user.getFamily())
                .isComplete(user.getIsComplete())
                .isActive(user.getIsActive())
                .companyId(user.getCompanyId())
                .userId(user.getUserId())
                .roleId(user.getRoleId())
                .companyName(user.getCompany().getName())
                .createDate(user.getCreatDate())
                .build();
    }

    @Transactional(readOnly = true)
    public GetDepositsUserResponse getDeposits(Long companyId) {
        log.info("Fetching company accounts for companyId: {}", companyId);

        BigDecimal companyIdBigDecimal = BigDecimal.valueOf(companyId);
        Company company = companyRepository.findById(companyIdBigDecimal)
                .orElseThrow(() -> new BaseException(
                        ERROR_COMPANY_NOT_FOUND_ERROR.getMessage(), ERROR_COMPANY_NOT_FOUND_ERROR.getCode()));

        CustomerExistenceInquiryRequest buildCustomerExistenceInquiryRequest = CustomerExistenceInquiryRequest.builder()
                .nationalCodeNo(company.getNationalId())
                .build();

        CustomerExistenceInquiryResponse customerExistenceInquiryResponse =
                parsianApiService.customerExistenceInquiryBlock(buildCustomerExistenceInquiryRequest);

        GetDepositsRequest buildGetDepositsRequest = GetDepositsRequest.builder()
                .cif(customerExistenceInquiryResponse.getCustomerNo())
                .build();

        GetDepositsResponse depositsBlock = parsianApiService.getDepositsBlock(buildGetDepositsRequest);

        return mapToGetDepositsUserResponse(depositsBlock);
    }

    private GetDepositsUserResponse mapToGetDepositsUserResponse(GetDepositsResponse response) {
        if (response == null || response.getDepositBeans() == null) {
            return GetDepositsUserResponse.builder()
                    .deposits(Collections.emptyList())
                    .totalRecord(0)
                    .build();
        }

        List<GetDepositsItemDTO> deposits = response.getDepositBeans().stream()
                .map(this::mapToGetDepositsItemDTO)
                .collect(Collectors.toList());

        return GetDepositsUserResponse.builder()
                .deposits(deposits)
                .totalRecord(response.getTotalRecord())
                .build();
    }

    private GetDepositsItemDTO mapToGetDepositsItemDTO(GetDepositsResponse.DepositBean bean) {
        return GetDepositsItemDTO.builder()
                .availableBalance(bean.getAvailableBalance())
                .branchCode(bean.getBranchCode())
                .branchName(bean.getBranchName())
                .depositNumber(bean.getDepositNumber())
                .depositTitle(bean.getDepositTitle())
                .iban(bean.getIban())
                .depositStatus(bean.getDepositStatus())
                .build();
    }


    @Transactional
    public BranchUserCreatedResponseDTO addUser(CreateUserRequest request, BigDecimal companyId) {

        String mobile = request.getMobile().trim();
        String nationalCode = request.getNationalCode().trim();

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("addUser companyId=%s", companyId)));


        if (userRepository.existsByMobileAndCompanyId(mobile, companyId)) {
            throw new BaseException(ErrorCode.MOBILE_ALREADY_EXISTS.getMessage(), ErrorCode.MOBILE_ALREADY_EXISTS.getCode(),
                    fmt("addUser mobile=%s companyId=%s", mobile, companyId));
        }

        if (userRepository.existsByCompanyIdAndNationalCode(companyId, nationalCode)) {
            throw new BaseException(ErrorCode.NATIONAL_ID_ALREADY_EXISTS.getMessage(), ErrorCode.NATIONAL_ID_ALREADY_EXISTS.getCode(),
                    fmt("addUser nationalCode=%s companyId=%s", nationalCode, companyId));
        }


        ServiceIDMatching serviceIDMatching =
                new ServiceIDMatching(request.getMobile(), 2, 0,
                        request.getNationalCode()
                );


        ServiceIDMatchingResponse validateShahkar = parsianApiService.getValidateShahkar(serviceIDMatching);

        if (validateShahkar.getResponse() != 200) {
            throw new BaseException(SHAHKAR_ERROR.getMessage(), SHAHKAR_ERROR.getCode(),
                    fmt("addUser shahkarResponse=%s mobile=%s nationalCode=%s",
                            validateShahkar.getResponse(), request.getMobile(), request.getNationalCode()));
        }


        getEstelam3T getEstelam3T = new getEstelam3T(
                new getEstelam3T.getEstelam3TInfo(
                        request.getBirthDate(),
                        request.getNationalCode()));


        GetEstelam3TResponse getEstelam3TResponse = parsianApiService.getInquiryCivilRegistry(getEstelam3T);


        if (!"200".equals(getEstelam3TResponse.getServiceStatus().getStatus())) {
            throw new BaseException(VALIDATECIVILREGISTERY_ERROR.getMessage(), VALIDATECIVILREGISTERY_ERROR.getCode(),
                    fmt("addUser serviceStatus=%s nationalCode=%s",
                            getEstelam3TResponse.getServiceStatus().getStatus(), request.getNationalCode()));
        }


        GetEstelam3TResponse.Estelam3TPersonInfoResult result = getEstelam3TResponse.getEstelam3TPersonInfoResult().get(0);

        User user = User.builder()
                .username(mobile)
                .passwordHash(passwordEncoder.encode(UUID.randomUUID().toString()))
                .passwordAlgo("BCrypt")
                .mobile(mobile)
                .nationalCode(nationalCode)
                .name(new String(Base64.getDecoder().decode(result.getName()),
                        StandardCharsets.UTF_8))
                .family(new String(Base64.getDecoder().decode(result.getFamily()),
                        StandardCharsets.UTF_8))
                .company(company)
                .roleId(BigDecimal.valueOf(Role.getRoleId(Role.USER)))
                .isActive(BigDecimal.ONE)
                .isLocked(BigDecimal.ZERO)
                .failedAttempts(BigDecimal.ZERO)
                .isSignature(request.isSignature() == true ? BigDecimal.ONE : BigDecimal.ZERO)
                .creatDate(LocalDateTime.now())
                .modifyDate(LocalDateTime.now())
                .isComplete(BigDecimal.ZERO)
                .activeMenu(BigDecimal.ZERO)
                .forceChangePassword(BigDecimal.ONE)
                .birthDate(request.getBirthDate())
                .shenasnameNo(String.valueOf(result.getShenasnameNo()))
                .shenasnameSeri(new String(Base64.getDecoder().decode(result.getShenasnameSeri()),
                        StandardCharsets.UTF_8))
                .fatherName(new String(Base64.getDecoder().decode(result.getFatherName()),
                        StandardCharsets.UTF_8))
                .gender(BigDecimal.valueOf(result.getGender()))
                .shenasnameSerial(String.valueOf(result.getShenasnameSerial()))
                .isComplete(BigDecimal.ONE)
                .build();

        User saved = userRepository.save(user);
        log.info("addUser  created userId: {} username: {} companyId: {}", saved.getUserId(), mobile, companyId);

        return BranchUserCreatedResponseDTO.builder()
                .userId(saved.getUserId())
                .username(saved.getUsername())
                .mobile(saved.getMobile())
                .nationalCode(saved.getNationalCode())
                .name(saved.getName())
                .family(saved.getFamily())
                .companyId(companyId)
                .roleId(saved.getRoleId())
                .build();
    }


    @Transactional
    public BranchUserCreatedResponseDTO disableUser(BigDecimal companyUserId, Long userId, Long companyId) {

        Optional<User> userbyId = userRepository.findAllByCompanyIdAndUserId(BigDecimal.valueOf(companyId), companyUserId);

        if (!userbyId.isPresent()) {
            throw new BaseException(USER_NOT_EXIST.getMessage(), USER_NOT_EXIST.getCode(),
                    fmt("disableUser companyUserId=%s",
                            companyUserId));
        }

        User user = userbyId.get();

        if (user.getIsSignature().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException(PRIMARY_USER_DEACTIVATION_FORBIDDEN.getMessage(), PRIMARY_USER_DEACTIVATION_FORBIDDEN.getCode(),
                    fmt("disableUser companyUserId=%s",
                            companyUserId));
        }


        user.setIsActive(BigDecimal.ZERO);


        User saved = userRepository.saveAndFlush(user);

        return BranchUserCreatedResponseDTO.builder()
                .userId(saved.getUserId())
                .username(saved.getUsername())
                .mobile(saved.getMobile())
                .nationalCode(saved.getNationalCode())
                .name(saved.getName())
                .family(saved.getFamily())
                .companyId(saved.getCompanyId())
                .roleId(saved.getRoleId())
                .isActive(saved.getIsActive())
                .isSignature(saved.getIsSignature())
                .build();

    }

    @Transactional
    public BranchUserCreatedResponseDTO enabelUser(BigDecimal companyUserId, Long userId, Long companyId) {

        Optional<User> userbyId = userRepository.findAllByCompanyIdAndUserId(BigDecimal.valueOf(companyId), companyUserId);

        if (!userbyId.isPresent()) {
            throw new BaseException(USER_NOT_EXIST.getMessage(), USER_NOT_EXIST.getCode(),
                    fmt("disableUser companyUserId=%s",
                            companyUserId));
        }

        User user = userbyId.get();

        if (user.getIsSignature().compareTo(BigDecimal.ONE) == 0) {
            throw new BaseException(PRIMARY_USER_DEACTIVATION_FORBIDDEN.getMessage(), PRIMARY_USER_DEACTIVATION_FORBIDDEN.getCode(),
                    fmt("disableUser companyUserId=%s",
                            companyUserId));
        }


        user.setIsActive(BigDecimal.ONE);


        User saved = userRepository.saveAndFlush(user);

        return BranchUserCreatedResponseDTO.builder()
                .userId(saved.getUserId())
                .username(saved.getUsername())
                .mobile(saved.getMobile())
                .nationalCode(saved.getNationalCode())
                .name(saved.getName())
                .family(saved.getFamily())
                .companyId(saved.getCompanyId())
                .roleId(saved.getRoleId())
                .isActive(saved.getIsActive())
                .isSignature(saved.getIsSignature())
                .build();

    }
}

