package caspco.ir.scf.controller;

import caspco.ir.scf.dto.*;
import caspco.ir.scf.dto.type.IssuanceDeadlineAccepted;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.api.BaratExternalService;
import caspco.ir.scf.service.BaratService;
import caspco.ir.scf.util.Role;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static caspco.ir.scf.exception.ErrorCode.*;

@RestController
@RequestMapping("/api/user/v1/barat")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class BaratController {

    private final BaratService baratService;

    private final BaratExternalService baratExternalService;

    private final SecurityContextUtil securityContextUtil;

    private final caspco.ir.scf.service.WorkflowService workflowService;

    private final caspco.ir.scf.service.PendingRequestService pendingRequestService;

    @GetMapping("/getBaratForSeller")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "درخواست عملیات مجاز برای فروشنده")
    public ResponseEntity<BaseResponse<List<BaratBuyerAllowResponseDTO>>> getBaratForSeller() {
        try {

            List<BaratBuyerAllowResponseDTO> baratForSellerService = baratService.getBaratForSellerService();
            return ResponseEntity.ok(BaseResponse.success(ErrorCode.GET_BARAT_FOR_OK.getMessage(), baratForSellerService));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForSeller", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت عملیات مجاز برای فروشنده",SELLER_ALLOWED_OPS_FETCH_FAILED.getCode()));
        }
    }

    @GetMapping("/getBaratForBuyer")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "درخواست عملیات مجاز برای خریدار")
    public ResponseEntity<BaseResponse<List<BaratBuyerAllowResponseDTO>>> getBaratForBuyer() {
        try {

            List<BaratBuyerAllowResponseDTO> baratForSellerService = baratService.getBaratForBuyerService();
            return ResponseEntity.ok(BaseResponse.success(ErrorCode.GET_BARAT_FOR_OK.getMessage(), baratForSellerService));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت عملیات مجاز برای خریدار", BUYER_ALLOWED_OPS_FETCH_FAILED.getCode()));
        }
    }


    @GetMapping("/getProviders")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست کلیه شعب تامین کننده")
    public ResponseEntity<BaseResponse<List<?>>> getProviders() {
        try {

            List<ProviderBranchResponseDTO> providers = baratService.getProviders();
            return ResponseEntity.ok(BaseResponse.success(ErrorCode.GET_PROVIDERS_FOR_OK.getMessage(), providers));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForSeller", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست کلیه شعب تامین کننده"));
        }
    }

    @GetMapping("/searchCompany")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "جستجوی شرکت بر اساس نام یا شناسه ملی")
    public ResponseEntity<BaseResponse<PageResponse<CompanySearchResultDTO>>> searchCompany(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String nationalId,
            @RequestParam(required = false) BigDecimal companyType,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }



            Sort sort = Sort.by(Sort.Direction.fromString("DESC".toUpperCase()), "companyId");
            Pageable pageable = PageRequest.of(page, size, sort);

            PageResponse<CompanySearchResultDTO> results = baratService.searchCompany(name, nationalId,companyType, pageable);

            return ResponseEntity.ok(BaseResponse.success("نتایج جستجو با موفقیت دریافت شد", results));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error searchCompany", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در جستجوی شرکت بر اساس نام یا شناسه ملی",COMPANY_FETCH_FAILED.getCode()));
        }
    }

    @PostMapping("/creditRequest")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "درخواست حد اعتباری")
    public ResponseEntity<BaseResponse<?>> creditRequest(@Valid @RequestBody CreditRequestDTO requestDto,
                                                         HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            List<CreditRequestResponseDTO> creditRequestResponseDTOS = baratService.creditRequest(requestDto, companyId, userId);

            return ResponseEntity.ok(BaseResponse.success(ErrorCode.CREDIT_REQUEST_OK.getMessage(), creditRequestResponseDTOS));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست حد اعتباری"));
        }
    }

    @PostMapping("/increaseCreditRequest")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "درخواست افزایش حد اعتباری")
    public ResponseEntity<BaseResponse<?>> increaseCreditRequest(@Valid @RequestBody IncreaseCreditRequestDTO requestDto,
                                                                 HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            List<CreditRequestResponseDTO> creditRequestResponseDTOS =
                    baratService.editCreditRequest(requestDto, companyId, userId, false);

            return ResponseEntity.ok(BaseResponse.success(ErrorCode.CREDIT_REQUEST_OK.getMessage(), creditRequestResponseDTOS));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست افزایش حد اعتباری",CREDIT_LIMIT_INCR_FAILED.getCode()));
        }
    }


    @PostMapping("/reNewCreditRequest")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "درخواست تمدید حد اعتباری")
    public ResponseEntity<BaseResponse<?>> renewCreditRequest(@Valid @RequestBody IncreaseCreditRequestDTO requestDto,
                                                              HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            List<CreditRequestResponseDTO> creditRequestResponseDTOS =
                    baratService.editCreditRequest(requestDto, companyId, userId, true);

            return ResponseEntity.ok(BaseResponse.success(ErrorCode.CREDIT_REQUEST_OK.getMessage(), creditRequestResponseDTOS));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست تمدید حد اعتباری"));
        }
    }


    @GetMapping("/getSuccessCreditList")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "لیست حد اعتباری های مشتری")
    public ResponseEntity<BaseResponse<?>> getCreditList(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            CreditAccountsResponseDTO creditList =
                    baratService.getCreditList(BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId), BigDecimal.ONE,BigDecimal.ONE);

            return ResponseEntity.ok(BaseResponse.success(ErrorCode.CREDIT_LISt_OK.getMessage(), creditList));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست حد اعتباری های مشتری"));
        }
    }


    @GetMapping("/getSuccessGamCreditList")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "لیست حد اعتباری های اوراق گام مشتری")
    public ResponseEntity<BaseResponse<?>> getSuccessGamCreditList(HttpServletRequest request) {
        try {

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            CreditAccountsResponseDTO creditList =
                    baratService.getCreditList(BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId), BigDecimal.ONE, BigDecimal.valueOf(2));

            return ResponseEntity.ok(BaseResponse.success(ErrorCode.CREDIT_LISt_OK.getMessage(), creditList));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getBaratForBuyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست حد اعتباری های مشتری"));
        }
    }


    @PostMapping("/getCreditRequest")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "همه درخواست های حد اعتباری")
    public ResponseEntity<BaseResponse<PageResponse<CreditRequestResponseDTO>>> getCreditRequest(
            @Valid @RequestBody(required = false) AllCreditRequestPageRequest pageRequest,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (role == Role.BRANCH && !securityContextUtil.hasValidBranchContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            // For ADMIN role, companyId is not needed (will be ignored in service)
            // For BRANCH role, companyId is required
            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            PageResponse<CreditRequestResponseDTO> pageResponse = baratService.getCreditRequests(
                    companyIdBigDecimal,
                    pageRequest.getPage(),
                    pageRequest.getSize(),
                    role, BigDecimal.ONE);

            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های اعتباری با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting credit requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت همه درخواست های حد اعتباری"));
        }
    }


    @PostMapping("/getCreditGamRequest")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "همه درخواست های حد اعتباری اوراق گام")
    public ResponseEntity<BaseResponse<PageResponse<CreditRequestResponseDTO>>> getCreditGamRequest(
            @Valid @RequestBody(required = false) AllCreditRequestPageRequest pageRequest,
            HttpServletRequest request) {
        try {


            Long currentCompanyId = securityContextUtil.getCurrentCompanyId(request);
            String currentUserRole = securityContextUtil.getCurrentUserRole(request);

            Role role = Role.fromValueSafe(currentUserRole);
            if (role == null) {
                log.warn("Invalid or null role: {}", currentUserRole);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (role == Role.BRANCH && !securityContextUtil.hasValidBranchContext(request)) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            // For ADMIN role, companyId is not needed (will be ignored in service)
            // For BRANCH role, companyId is required
            BigDecimal companyIdBigDecimal = currentCompanyId != null
                    ? BigDecimal.valueOf(currentCompanyId)
                    : null;


            PageResponse<CreditRequestResponseDTO> pageResponse = baratService.getCreditRequests(
                    companyIdBigDecimal,
                    pageRequest.getPage(),
                    pageRequest.getSize(),
                    role, BigDecimal.valueOf(2));

            return ResponseEntity.ok(BaseResponse.success("دریافت لیست درخواست‌های اعتباری اوراق گام با موفقیت انجام شد", pageResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting credit requests", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت همه درخواست های حد اعتباری اوراق گام"));
        }
    }


    @PostMapping("/searchCompany")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "جستجوی شرکت بر اساس کد ملی")
    public ResponseEntity<BaseResponse<CompanyResponseDTO>> searchCompanyByNationalId(
            @Valid @RequestBody SearchCompanyByNationalIdRequest request) {
        try {
            CompanyResponseDTO company = baratService.searchCompanyByNationalId(request.getNationalId());

            if (company != null) {
                return ResponseEntity.ok(BaseResponse.success("شرکت با موفقیت یافت شد", company));
            } else {
                return ResponseEntity.ok(BaseResponse.error("شرکتی با این کد ملی یافت نشد", ErrorCode.USER_NOT_FOUND.getCode()));
            }
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error searching company by national ID: {}", request.getNationalId(), e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت جستجوی شرکت بر اساس کد ملی"));
        }
    }


    @PostMapping(value = "/financialRequest", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست مالی با لیست فاکتورها و فایل‌های مربوطه")
    public ResponseEntity<BaseResponse<?>> financialRequest(
            @RequestPart(value = "data", required = true) @Valid FinancialRequestDTO data,
            @RequestPart(value = "files", required = true) List<MultipartFile> files,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            // Also support indexed files (file0, file1, etc.) from MultipartHttpServletRequest
            Map<String, MultipartFile> filesMap = null;
            if (request instanceof MultipartHttpServletRequest) {
                MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
                filesMap = multipartRequest.getFileMap();

                // If files list is empty but we have indexed files, use those
                if ((files == null || files.isEmpty()) && filesMap != null && !filesMap.isEmpty()) {
                    // Extract indexed files (file0, file1, etc.)
                    List<MultipartFile> indexedFiles = new java.util.ArrayList<>();
                    for (int i = 0; i < data.getInvoices().size(); i++) {
                        String fileKey = "file" + i;
                        MultipartFile file = filesMap.get(fileKey);
                        if (file != null && !file.isEmpty()) {
                            indexedFiles.add(file);
                        } else {
                            indexedFiles.add(null); // Keep index alignment
                        }
                    }
                    files = indexedFiles;
                }
            }

            // Validate that invoices list and files list have the same size
            if (files == null || files.size() != data.getInvoices().size()) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error(
                                "تعداد فایل‌ها باید با تعداد فاکتورها برابر باشد. تعداد فاکتورها: " +
                                        data.getInvoices().size() + "، تعداد فایل‌ها: " +
                                        (files != null ? files.size() : 0),
                                ErrorCode.INVALID_REQUEST.getCode()));
            }

            // Process the financial request with files
            baratService.financialRequest(data, files, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست مالی با " + data.getInvoices().size() + " فاکتور با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial request", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست مالی با لیست فاکتورها و فایل های مربوطه"));
        }
    }

    @PostMapping(value = "/financialRequestWithoutFiles", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست مالی با لیست فاکتورها (بدون فایل پیوست)")
    public ResponseEntity<BaseResponse<?>> financialRequestWithoutFiles(
            @Valid @RequestBody FinancialRequestWithoutFilesDTO data,
            HttpServletRequest request) {
        try {

            if(!IssuanceDeadlineAccepted.ACCEPTED.equals(data.getIssuanceDeadlineAccepted())) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error("لطفاً اقرار نامه را تأیید فرمائید"));
            }

            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            baratService.financialRequestWithoutFiles(data, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست مالی با " + data.getInvoices().size() + " فاکتور با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial request without files", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست مالی بدون فایل پیوست"));
        }
    }

    @PostMapping(value = "/financialTransferRequestWithoutFiles", consumes = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست انتقال مالی با لیست فاکتورها (بدون فایل پیوست)")
    public ResponseEntity<BaseResponse<?>> financialTransferRequestWithoutFiles(
            @Valid @RequestBody FinancialTransferRequestWithoutFilesDTO data,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            baratService.financialTransferRequestWithoutFiles(data, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست انتقال مالی با " + data.getInvoices().size() + " فاکتور با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial transfer request without files", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست انتقال مالی بدون فایل پیوست"));
        }
    }

    @PostMapping(value = "/financialTransferRequestFromInvoiceFile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست انتقال مالی با فایل CSV/Excel فاکتورها")
    public ResponseEntity<BaseResponse<?>> financialTransferRequestFromInvoiceFile(
            @RequestPart(value = "data", required = true) @Valid FinancialTransferRequestFromInvoiceFileDTO data,
            @RequestPart(value = "invoiceFile", required = true) MultipartFile invoiceFile,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            ParsedInvoiceFileDTO parsedInvoiceFile = baratService.financialTransferRequestFromInvoiceFile(
                    data, invoiceFile, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست انتقال مالی با " + parsedInvoiceFile.getInvoices().size() + " فاکتور و مجموع مبلغ "
                            + parsedInvoiceFile.getInvoiceTotalAmount() + " با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial transfer request from invoice file", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست انتقال مالی از فایل فاکتور"));
        }
    }

    @PostMapping(value = "/financialRequestFromInvoiceFile", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست مالی با فایل CSV/Excel فاکتورها")
    public ResponseEntity<BaseResponse<?>> financialRequestFromInvoiceFile(
            @RequestPart(value = "data", required = true) @Valid FinancialRequestInvoiceFileDTO data,
            @RequestPart(value = "invoiceFile", required = true) MultipartFile invoiceFile,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            ParsedInvoiceFileDTO parsedInvoiceFile = baratService.financialRequestFromInvoiceFile(
                    data, invoiceFile, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست مالی با " + parsedInvoiceFile.getInvoices().size() + " فاکتور و مجموع مبلغ "
                            + parsedInvoiceFile.getInvoiceTotalAmount() + " با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial request from invoice file", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست مالی از فایل فاکتور"));
        }
    }

    @GetMapping("/pendingRequestsForBuyer")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست درخواست‌های مالی در انتظار اقدام خریدار")
    public ResponseEntity<BaseResponse<List<caspco.ir.scf.dto.PendingFinancingRequestDTO>>> getPendingRequestsForBuyer(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            if (userRole == null) {
                userRole = "USER"; // Default role
            }

            List<caspco.ir.scf.dto.PendingFinancingRequestDTO> pendingRequests =
                    workflowService.getPendingRequestsForBuyer(BigDecimal.valueOf(companyId), userRole);

            return ResponseEntity.ok(BaseResponse.success(
                    "لیست درخواست‌های در انتظار اقدام خریدار با موفقیت دریافت شد",
                    pendingRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting pending requests for buyer", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست درخواست‌های مالی در انتظار اقدام خریدار"));
        }
    }

    @GetMapping("/pendingRequestsForSeller")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "دریافت لیست درخواست‌های مالی در انتظار اقدام فروشنده")
    public ResponseEntity<BaseResponse<List<PendingFinancingRequestDTO>>> getPendingRequestsForSeller(
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            if (userRole == null) {
                userRole = "USER"; // Default role
            }

            List<caspco.ir.scf.dto.PendingFinancingRequestDTO> pendingRequests =
                    workflowService.getPendingRequestsForSeller(BigDecimal.valueOf(companyId), userRole);

            return ResponseEntity.ok(BaseResponse.success(
                    "لیست درخواست‌های در انتظار اقدام فروشنده با موفقیت دریافت شد",
                    pendingRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting pending requests for seller", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست درخواست‌های مالی در انتظار اقدام فروشنده"));
        }
    }

    @GetMapping("/pendingRequestsForBank")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN')")
    @Operation(summary = "دریافت لیست درخواست‌های مالی در انتظار اقدام بانک/شعبه")
    public ResponseEntity<BaseResponse<List<PendingFinancingRequestDTO>>> getPendingRequestsForBank(
            @RequestParam BigDecimal providerBranchId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (userRole == null) {
                userRole = "BRANCH";
            }

            List<PendingFinancingRequestDTO> pendingRequests =
                    workflowService.getPendingRequestsForBank(providerBranchId, userRole);

            return ResponseEntity.ok(BaseResponse.success(
                    "لیست درخواست‌های در انتظار اقدام بانک با موفقیت دریافت شد",
                    pendingRequests));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting pending requests for bank", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست درخواست‌های مالی در انتظار اقدام بانک/شعبه"));
        }
    }

//    @GetMapping("/pendingRequestsForBuyerByType")
//    @PreAuthorize("hasRole('USER')")
//    @Operation(summary = "دریافت لیست درخواست‌های مالی در انتظار اقدام خریدار (گروه‌بندی شده بر اساس نوع)")
//    public ResponseEntity<BaseResponse<caspco.ir.scf.dto.PendingRequestsByTypeResponseDTO>> getPendingRequestsForBuyerByType(
//            HttpServletRequest request) {
//        try {
//            Long userId = securityContextUtil.getCurrentUserId(request);
//            Long companyId = securityContextUtil.getCurrentCompanyId(request);
//            String userRole = securityContextUtil.getCurrentUserRole(request);
//
//            if (userId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
//            }
//
//            if (companyId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error("Company ID not found in token", ErrorCode.INVALID_TOKEN.getCode()));
//            }
//
//            if (userRole == null) {
//                userRole = "USER";
//            }
//
//            caspco.ir.scf.dto.PendingRequestsByTypeResponseDTO result =
//                    pendingRequestService.getPendingRequestsByTypeForBuyer(BigDecimal.valueOf(companyId), userRole);
//
//            return ResponseEntity.ok(BaseResponse.success(
//                    "لیست درخواست‌های در انتظار اقدام خریدار با موفقیت دریافت شد",
//                    result));
//        } catch (Exception e) {
//            log.error("Error getting pending requests for buyer by type", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("Failed to get pending requests: " + e.getMessage()));
//        }
//    }

//    @GetMapping("/pendingRequestsForSellerByType")
//    @PreAuthorize("hasRole('USER')")
//    @Operation(summary = "دریافت لیست درخواست‌های مالی در انتظار اقدام فروشنده (گروه‌بندی شده بر اساس نوع)")
//    public ResponseEntity<BaseResponse<caspco.ir.scf.dto.PendingRequestsByTypeResponseDTO>> getPendingRequestsForSellerByType(
//            HttpServletRequest request) {
//        try {
//            Long userId = securityContextUtil.getCurrentUserId(request);
//            Long companyId = securityContextUtil.getCurrentCompanyId(request);
//            String userRole = securityContextUtil.getCurrentUserRole(request);
//
//            if (userId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
//            }
//
//            if (companyId == null) {
//                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
//                        .body(BaseResponse.error("Company ID not found in token", ErrorCode.INVALID_TOKEN.getCode()));
//            }
//
//            if (userRole == null) {
//                userRole = "USER";
//            }
//
//            caspco.ir.scf.dto.PendingRequestsByTypeResponseDTO result =
//                    pendingRequestService.getPendingRequestsByTypeForSeller(BigDecimal.valueOf(companyId), userRole);
//
//            return ResponseEntity.ok(BaseResponse.success(
//                    "لیست درخواست‌های در انتظار اقدام فروشنده با موفقیت دریافت شد",
//                    result));
//        } catch (Exception e) {
//            log.error("Error getting pending requests for seller by type", e);
//            return ResponseEntity.badRequest()
//                    .body(BaseResponse.error("Failed to get pending requests: " + e.getMessage()));
//        }
//    }

    @GetMapping("/allowedActions/{financingRequestsId}")
    @PreAuthorize("hasAnyRole('BRANCH','BRANCHM','BRANCHH','ADMIN','USER')")
    @Operation(summary = "دریافت لیست عملیات‌های مجاز برای یک درخواست مالی")
    public ResponseEntity<BaseResponse<caspco.ir.scf.dto.AllowedActionsResponseDTO>> getAllowedActions(
            @PathVariable BigDecimal financingRequestsId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (userRole == null) {
                userRole = "USER"; // Default role
            }

            caspco.ir.scf.dto.AllowedActionsResponseDTO allowedActions =
                    workflowService.getAllowedActions(financingRequestsId, userRole);

            return ResponseEntity.ok(BaseResponse.success(
                    "لیست عملیات‌های مجاز با موفقیت دریافت شد",
                    allowedActions));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting allowed actions for financing request: {}", financingRequestsId, e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در دریافت لیست عملیات‌های مجاز برای یک درخواست مالی"));
        }
    }


    @GetMapping("/pendingRequestsForPay/{financialId}")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "پرداخت تمبر مالیاتی")
    public ResponseEntity<BaseResponse<?>> pendingRequestsForPay(
            @PathVariable BigDecimal financialId,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }


            PaymentResponseDTO paymentNumberResponse =
                    baratService.pendingRequestsForPay(financialId, companyId, userId);

            return ResponseEntity.ok(BaseResponse.success(
                    "دریافت اطلاعات پرداخت تمبر مالیاتی با موفقیت انجام شد",
                    paymentNumberResponse));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error getting pending requests for bank", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در پرداخت تمبر مالیاتی"));
        }
    }


    @PostMapping(value = "/financialRequestTranser", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست انتقال بخشی یا کامل")
    public ResponseEntity<BaseResponse<?>> financialRequestTranser(
            @RequestPart(value = "data", required = true) @Valid FinancialRequestTransferDTO data,
            @RequestPart(value = "files", required = true) List<MultipartFile> files,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }

            // Also support indexed files (file0, file1, etc.) from MultipartHttpServletRequest
            Map<String, MultipartFile> filesMap = null;
            if (request instanceof MultipartHttpServletRequest) {
                MultipartHttpServletRequest multipartRequest = (MultipartHttpServletRequest) request;
                filesMap = multipartRequest.getFileMap();

                // If files list is empty but we have indexed files, use those
                if ((files == null || files.isEmpty()) && filesMap != null && !filesMap.isEmpty()) {
                    // Extract indexed files (file0, file1, etc.)
                    List<MultipartFile> indexedFiles = new java.util.ArrayList<>();
                    for (int i = 0; i < data.getInvoices().size(); i++) {
                        String fileKey = "file" + i;
                        MultipartFile file = filesMap.get(fileKey);
                        if (file != null && !file.isEmpty()) {
                            indexedFiles.add(file);
                        } else {
                            indexedFiles.add(null); // Keep index alignment
                        }
                    }
                    files = indexedFiles;
                }
            }

            // Validate that invoices list and files list have the same size
            if (files == null || files.size() != data.getInvoices().size()) {
                return ResponseEntity.badRequest()
                        .body(BaseResponse.error(
                                "تعداد فایل‌ها باید با تعداد فاکتورها برابر باشد. تعداد فاکتورها: " +
                                        data.getInvoices().size() + "، تعداد فایل‌ها: " +
                                        (files != null ? files.size() : 0),
                                ErrorCode.INVALID_REQUEST.getCode()));
            }

            // Process the financial request with files
            baratService.financialRequestTransfer(data, files, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    "درخواست مالی با " + data.getInvoices().size() + " فاکتور با موفقیت ثبت شد",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial request", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست مالی با لیست فاکتورها و فایل های مربوطه"));
        }
    }

    @PostMapping(value = "/financialRequestDiscount")
    @PreAuthorize("hasRole('USER')")
    @Operation(summary = "ثبت درخواست تنزیل تنزیل بخشی یا کامل")
    public ResponseEntity<BaseResponse<?>> financialRequestDiscount(
            @RequestBody @Valid FinancialRequestDiscountDTO data,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            Long companyId = securityContextUtil.getCurrentCompanyId(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_TOKEN.getMessage(), ErrorCode.INVALID_TOKEN.getCode()));
            }

            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(BaseResponse.error(ErrorCode.INVALID_COMPANY_TOKEN.getMessage(), ErrorCode.INVALID_COMPANY_TOKEN.getCode()));
            }


            // Process the financial request with files
            baratService.financialRequestDiscount(data, BigDecimal.valueOf(companyId), BigDecimal.valueOf(userId));

            return ResponseEntity.ok(BaseResponse.success(
                    " ثبت درخواست تنزیل با موفقیت انجام شد  ",
                    null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error submitting financial request", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت درخواست تنزیل"));
        }
    }


}

