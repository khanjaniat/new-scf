package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.service.CompanyBusinessService;
import caspco.ir.scf.service.CompanyService;
import caspco.ir.scf.service.RegistrationService;
import caspco.ir.scf.service.UserService;
import caspco.ir.scf.util.Role;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/user/v1/registration")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
@Validated
public class UserController {

    private final UserService userService;
    private final SecurityContextUtil securityContextUtil;

    private final RegistrationService registrationService;
    private final CompanyBusinessService companyBusinessService;
    private final CompanyService companyService;


    @GetMapping("/getSsoUser")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت اطلاعات کاربر شعبه")
    public ResponseEntity<BaseResponse<SsoUserDTO>> getSsoUser(HttpServletRequest request) {
        try {
            if (!securityContextUtil.hasValidStaffContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            String username = securityContextUtil.getCurrentUsername(request);
            String role = securityContextUtil.getCurrentUserRole(request);

            if (username == null || username.isBlank()) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            BigDecimal roleId = resolveSsoRoleId(role);
            if (roleId == null) {
                //TODO lotus role
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(INVALID_ROLE_TOKEN.getMessage(), INVALID_ROLE_TOKEN.getCode()));

            }

            SsoUserDTO ssoUser = SsoUserDTO.builder()
                    .name(securityContextUtil.getCurrentDisplayName(request))
                    .branchName(securityContextUtil.getCurrentBranchName(request))
                    .position(securityContextUtil.getCurrentPosition(request))
                    .roleId(roleId)
                    .build();

            log.info("getSsoUser - username: {}, displayName: {}, role: {}, roleId: {}, branchId: {}",
                    username, ssoUser.getName(), role, roleId, securityContextUtil.getCurrentBranchId(request));

            return ResponseEntity.ok(BaseResponse.success("اطلاعات کاربر با موفقیت دریافت شد", ssoUser));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات کاربر",USER_INFO_FETCH_FAILED.getCode()));
        }
    }

    private static BigDecimal resolveSsoRoleId(String role) {
        if (role == null || role.isBlank()) {
            return null;
        }

        Integer roleIdFromName = Role.getRoleIdFromString(role);
        if (roleIdFromName != null) {
            return BigDecimal.valueOf(roleIdFromName);
        }

        try {
            return BigDecimal.valueOf(Role.fromRoleId(new BigDecimal(role.trim())).getRoleId());
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }


    @GetMapping("/getUser")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "دریافت اطلاعات کاربر")
    public ResponseEntity<BaseResponse<UserCompleteDTO>> getCompleteUserDataByToken(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);

            UserCompleteDTO userData = userService.getCompleteUserDataById(userId);

            return ResponseEntity.ok(BaseResponse.success("اطلاعات کاربر با موفقیت دریافت شد", userData));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات کاربر", USER_INFO_FETCH_FAILED.getCode()));
        }
    }


    @PostMapping("/inquiryCivilRegistry")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "استعلام اطلاعات کاربر ثبت نام کننده")
    public ResponseEntity<BaseResponse<CivilRegisterResponseDTO>> getCivilRegistry(
            @Valid @RequestBody CivilRegistryInquiryRequest requestDto,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);

            CivilRegisterResponseDTO civilRegisterResponseDTO =
                    registrationService.inquiryCivilRegistry(requestDto, userId);


            return ResponseEntity.ok(BaseResponse.success(GET_CIVILREGISTERY_OK.getMessage(), civilRegisterResponseDTO));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(REGISTERING_USER_INQUIRY_FAILED.getMessage(),REGISTERING_USER_INQUIRY_FAILED.getCode()));
        }
    }

    @PostMapping("/completeCivilRegistry")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "تکمیل ثبت نام اطلاعات کاربر ثبت نام کننده")
    public ResponseEntity<BaseResponse<UserResponseDTO>> completeCivilRegistry(
            @Valid @RequestBody CivilRegistryCompelteRequest requestDto,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);


            UserResponseDTO userResponseDTO = registrationService.completeCivilRegistry(requestDto, userId);


            return ResponseEntity.ok(BaseResponse.success(COMPLETE_CIVILREGISTERY_OK.getMessage(), userResponseDTO));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در تکمیل ثبت نام اطلاعات کاربر ثبت نام کننده"));
        }
    }

    @GetMapping("/getCivilRegistryData")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت اطلاعات ثبت‌شده هویتی کاربر")
    public ResponseEntity<BaseResponse<CivilRegistryCompleteResponse>> getCivilRegistryData(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting civil registry data for userId: {}", userId);

            CivilRegistryCompleteResponse data = registrationService.getCivilRegistryCompleteData(userId);

            return ResponseEntity.ok(BaseResponse.success("اطلاعات هویتی با موفقیت دریافت شد", data));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting civil registry data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات هویتی",IDENTITY_INFO_FETCH_FAILED.getCode()));
        }
    }


    @PostMapping(value = "/completeRealCompanyBusiness", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "تکمیل اطلاعات  شخص حقیقی")
    public ResponseEntity<BaseResponse<CompanyResponseDTO>> completeRealCompanyBusiness(
            @RequestPart(value = "data", required = true) @Valid RealCompanyBusinessDataRequest data,
            @RequestPart(value = "businessLicense", required = true) MultipartFile businessLicense,
            HttpServletRequest request) {
        try {
            // Validate file
            if (businessLicense == null || businessLicense.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("Business license file is required", INVALID_REQUEST.getCode()));
            }

            // Validate file type (optional - you can add more validation)
            String contentType = businessLicense.getContentType();
            if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
                log.warn("Invalid file type received: {}", contentType);
            }

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Creating company business for userId: {}, companyId: {}, fileSize: {} bytes, contentType: {}",
                    userId, companyId, businessLicense.getSize(), contentType);

            CompanyResponseDTO companyBusinessWithImage =
                    companyBusinessService.createRealCompanyBusiness(data, userId, BigDecimal.valueOf(companyId), businessLicense);

            return ResponseEntity.ok(BaseResponse.success(COMPLETE_COMPANY_OK.getMessage(), companyBusinessWithImage));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating company business", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در تکمیل اطلاعات  شخص حقیقی", REAL_PERSON_INFO_COMPLETION_FAILED.getCode()));
        }
    }

    @GetMapping("/getRealCompanyBusinessData")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت اطلاعات ثبت‌شده شخص حقیقی")
    public ResponseEntity<BaseResponse<RealCompanyBusinessDataResponse>> getRealCompanyBusinessData(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting real company business data for userId: {}, companyId: {}", userId, companyId);

            RealCompanyBusinessDataResponse data = companyBusinessService.getRealCompanyBusinessData(
                    BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("اطلاعات شخص حقیقی با موفقیت دریافت شد", data));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting real company business data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات شخص حقیقی",REAL_PERSON_INFO_FETCH_FAILED.getCode()));
        }
    }


    @PostMapping(value = "/completeLegalCompanyBusiness", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "تکمیل اطلاعات  شخص حقوقی")
    public ResponseEntity<BaseResponse<CompanyResponseDTO>> completeLegalCompanyBusiness(
            @RequestPart(value = "data", required = true) @Valid LegalCompanyBusinessDataRequest data,
            @RequestPart(value = "officialNewspaper", required = true) MultipartFile officialNewspaper,
            HttpServletRequest request) {
        try {
            // Validate file
            if (officialNewspaper == null || officialNewspaper.isEmpty()) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("Business license file is required", INVALID_REQUEST.getCode()));
            }

            // Validate file type (optional - you can add more validation)
            String contentType = officialNewspaper.getContentType();
            if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
                log.warn("Invalid file type received: {}", contentType);
            }

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Creating company business for userId: {}, companyId: {}, fileSize: {} bytes, contentType: {}",
                    userId, companyId, officialNewspaper.getSize(), contentType);

            CompanyResponseDTO companyBusinessWithImage =
                    companyBusinessService.createLegalCompanyBusiness(data, userId, BigDecimal.valueOf(companyId), officialNewspaper);

            return ResponseEntity.ok(BaseResponse.success(COMPLETE_COMPANY_OK.getMessage(), companyBusinessWithImage));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating company business", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در تکمیل اطلاعات  شخص حقوقی",LEGAL_PERSON_INFO_COMPLETION_FAILED.getCode()));
        }
    }

    @GetMapping("/getLegalCompanyBusinessData")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت اطلاعات ثبت‌شده شخص حقوقی")
    public ResponseEntity<BaseResponse<LegalCompanyBusinessDataResponse>> getLegalCompanyBusinessData(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting legal company business data for userId: {}, companyId: {}", userId, companyId);

            LegalCompanyBusinessDataResponse data = companyBusinessService.getLegalCompanyBusinessData(
                    BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("اطلاعات شخص حقوقی با موفقیت دریافت شد", data));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting legal company business data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات شخص حقوقی",LEGAL_PERSON_INFO_FETCH_FAILED.getCode()));
        }
    }

    /**
     * Get all provinces
     */
//    @GetMapping("/getProvinces")
//    @PreAuthorize("hasRole('USER')")
//    @Operation(summary = "دریافت  لیست استان")
//    public ResponseEntity<BaseResponse<List<ProvinceDTO>>> getProvinces() {
//        try {
//            log.info("Getting all provinces");
//            List<ProvinceDTO> provinceDTOs = userService.getAllProvinces();
//            return ResponseEntity.ok(BaseResponse.success("Provinces retrieved successfully", provinceDTOs));
//        } catch (Exception e) {
//            log.error("Error getting provinces", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("Failed to retrieve provinces: " + e.getMessage()));
//        }
//    }

    /**
     * Get cities by province ID
     */
    @GetMapping("/getCities")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت  لیست شهرهای هر استان")
    public ResponseEntity<BaseResponse<List<CityDTO>>> getCities() {
        try {
            log.info("Getting cities for provinceId");
            List<CityDTO> cityDTOs = userService.getCities();
            return ResponseEntity.ok(BaseResponse.success("Cities retrieved successfully", cityDTOs));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting cities for : {}", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت  لیست شهرها"));
        }
    }

    @GetMapping("/inquiryPostCode/{postCode}")
    @PreAuthorize("hasAnyRole('USER','BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "استعلام کد پستی")
    public ResponseEntity<BaseResponse<String>> getPostCode(
            @PathVariable
            @NotBlank(message = "کد پستی الزامی است")
            @Pattern(regexp = "\\d{10}", message = "کد پستی 10 رقم می باشد") String postCode,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);


            String address = registrationService.inquiryPostCode(postCode, userId);


            return ResponseEntity.ok(BaseResponse.success(GET_CIVILREGISTERY_OK.getMessage(), address));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در استعلام کد پستی"));
        }
    }


    @GetMapping("/getOwnRegistrationData")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت اطلاعات ثبت‌ نام خود (شرکت، حساب‌ها، امضاها، مدارک)")
    public ResponseEntity<BaseResponse<UserOwnRegistrationDataDTO>> getOwnRegistrationData(HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting own registration data for userId: {}, companyId: {}", userId, companyId);

            UserOwnRegistrationDataDTO data = companyService.getOwnRegistrationData(
                    BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success("اطلاعات ثبت ‌نام با موفقیت دریافت شد", data));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting own registration data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت اطلاعات ثبت‌ نام",REGISTRATION_INFO_FETCH_FAILED.getCode()));
        }
    }


//    @GetMapping("/getCompanyData")
//    @PreAuthorize("hasRole('USER')")
//    @Operation(summary = "دریافت اطلاعات ثبت‌ نام شرکت")
//    public ResponseEntity<BaseResponse<?>> getCompanyData(HttpServletRequest request) {
//        try {
//            Long userId = securityContextUtil.getCurrentUserId(request);
//            if (userId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
//            }
//
//            Long companyId = securityContextUtil.getCurrentCompanyId(request);
//            if (companyId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
//            }
//
//            log.info("Getting own registration data for userId: {}, companyId: {}", userId, companyId);
//
//            Company cumponyData = companyService.getCompanyData(
//                    BigDecimal.valueOf(companyId));
//
//            return ResponseEntity.ok(BaseResponse.success("اطلاعات ثبت ‌نام شرکت با موفقیت دریافت شد",
//                    cumponyData));
//        } catch (BaseException e) {
//            throw e;
//        } catch (Exception e) {
//            log.error("Error getting own registration data", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("خطا در دریافت اطلاعات ثبت‌ نام"));
//        }
//    }

    @GetMapping("/getSignature")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست صاجبین امضا")
    public ResponseEntity<BaseResponse<List<CompanySignatureResponseDTO>>> getSignature(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("getSignature data for userId from token: {}", userId);

            List<CompanySignatureResponseDTO> signatureDataById = userService.getSignatureDataById(companyId);

            return ResponseEntity.ok(BaseResponse.success(COMPLETE_SIGNATURE_OK.getMessage(), signatureDataById));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getSignature user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست صاجبین امضا"));
        }
    }

    @GetMapping("/getSignatureDistinct")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست یکتای کد ملی صاحبین امضا به تفکیک شرکت")
    public ResponseEntity<BaseResponse<List<String>>> getSignatureDistinct(HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("getSignatureDistinct for userId: {} companyId: {}", userId, companyId);

            List<String> nationalCodes = userService.getSignatureDistinctNationalCodes(companyId);

            return ResponseEntity.ok(BaseResponse.success(
                    "لیست یکتای کد ملی صاحبین امضا با موفقیت دریافت شد",
                    nationalCodes));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getSignatureDistinct", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست یکتای کد ملی صاحبین امضا"));
        }
    }

    @GetMapping("/activeMenu/{allowMenuTree}")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "فعال کردن منو تری")
    public ResponseEntity<BaseResponse<?>> activeMenu(
            @PathVariable Boolean allowMenuTree,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("activeMenu data for userId from token: {}", userId);
            BigDecimal allowMenuTreeBigDecimal = allowMenuTree == true ? BigDecimal.ONE : BigDecimal.ZERO;
            userService.activeMenu(userId, allowMenuTreeBigDecimal);

            return ResponseEntity.ok(BaseResponse.success("تغییر وضعیت منو تری با موفقیت ثبت شد", null));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error activeMenu user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در فعال کردن منو"));
        }
    }


    @PostMapping("/completeSignatureData")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "تکمیل ثبت نام اطلاعات کاربر ثبت نام کننده")
    public ResponseEntity<BaseResponse<?>> completeSignatureData(
            @Valid @RequestBody CompleteSignatureDTO requestDto,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);


            CompleteSignatureResponseDTO completeSignatureResponseDTO = registrationService.CompleteSignature(
                    requestDto,
                    BigDecimal.valueOf(companyId),
                    BigDecimal.valueOf(userId));

            if (completeSignatureResponseDTO.isCrsIsValid()) {
                return ResponseEntity.ok(BaseResponse.success("اطلاعات صاحبین امضا با موفقیت بروز رسانی شد، برای شما گواهی امضای دیجیتال فعال وجود دارد لطفا نسبت به امضای قرارداد اقدام نمایید", completeSignatureResponseDTO));
            } else {
                return ResponseEntity.ok(BaseResponse.success("اطلاعات صاحبین امضا با موفقیت بروز رسانی شد، برای شما گواهی امضای فعال وحود ندارد لطفا نسبت به  صدور گواهی امضای دیجیتال اقدام نمایید سپس قرارداد را امضا نمایید", completeSignatureResponseDTO));

            }


        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting complete user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در تکمیل ثبت نام اطلاعات کاربر ثبت نام کننده"));
        }
    }


    @GetMapping("/confirmSignature")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "تایید  لیست صاجبین امضا")
    public ResponseEntity<BaseResponse<?>> configrmSignature(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("getSignature data for userId from token: {}", userId);

            userService.completeSignatureStep(companyId);

            return ResponseEntity.ok(BaseResponse.success(COMPLETE_SIGNATURE_OK.getMessage(), null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getSignature user data by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست صاجبین امضا"));
        }
    }


    @GetMapping("/getDeposits")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست حساب ها")
    public ResponseEntity<BaseResponse<GetDepositsUserResponse>> getDeposits(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_COMPANY_TOKEN.getMessage(), INVALID_COMPANY_TOKEN.getCode()));
            }

            log.info("getDeposits for userId from token: {}", userId);

            GetDepositsUserResponse deposits = registrationService.getDeposits(companyId);

            return ResponseEntity.ok(BaseResponse.success("لیست حساب‌ها با موفقیت دریافت شد", deposits));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getDeposits by token", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست حساب‌ها"));
        }
    }


    @PostMapping("/addUser")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ایجاد کاربر  برای مشتریان")
    public ResponseEntity<BaseResponse<BranchUserCreatedResponseDTO>> addUser(
            @Valid @RequestBody CreateUserRequest requestDTO,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("addUser - UserId: {}, companyId: {}, NationalCode: {}",
                    userId, companyId, requestDTO.getNationalCode());

            BranchUserCreatedResponseDTO created = registrationService.addUser(
                    requestDTO, BigDecimal.valueOf(companyId));
            return ResponseEntity.ok(BaseResponse.success("کاربر  با موفقیت ایجاد شد", created));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error addUser", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ایجاد کاربر ",USER_CREATION_FAILED.getCode()));
        }
    }


    @GetMapping("/disableUser/{companyUserId}")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "غیر فعال کردن کاربر")
    public ResponseEntity<BaseResponse<?>> disableUser(
            @PathVariable BigDecimal companyUserId,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);


            BranchUserCreatedResponseDTO branchUserCreatedResponseDTO =
                    registrationService.disableUser(companyUserId, userId, companyId);


            return ResponseEntity.ok(BaseResponse.success("کاربر با موفقیت غیر فعال شد",
                    branchUserCreatedResponseDTO));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error disableUser ", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در غیر فعال کردن کاربر",USER_DEACTIVATION_FAILED.getCode()));
        }
    }

    @GetMapping("/enabelUser/{companyUserId}")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "غیر فعال کردن کاربر")
    public ResponseEntity<BaseResponse<?>> enabelUser(
            @PathVariable BigDecimal companyUserId,
            HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Getting complete user data for userId from token: {}", userId);


            BranchUserCreatedResponseDTO branchUserCreatedResponseDTO =
                    registrationService.enabelUser(companyUserId, userId, companyId);


            return ResponseEntity.ok(BaseResponse.success("کاربر با موفقیت غیر فعال شد",
                    branchUserCreatedResponseDTO));

        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error disableUser ", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در غیر فعال کردن کاربر",USER_DEACTIVATION_FAILED.getCode()));
        }
    }
}

