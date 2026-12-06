package caspco.ir.scf.controller.gam;


import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.gam.product.GamCreditData;
import caspco.ir.scf.dto.gam.product.GamCreditRequest;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.gam.product.service.GamCreditRetrievalService;
import caspco.ir.scf.service.gam.product.service.GamCreditUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/gam/v2/product")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class ProductController {

    private final GamCreditRetrievalService gamInstituteCreditFetchService;
    private final GamCreditUpdateService gamCreditUpdateService;

    @GetMapping("/inquiry/instituteCredit")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "استعلام سقف ضمانت مؤسسه اعتباری")
    public ResponseEntity<BaseResponse<GamCreditData>> getInstituteCredit() {
        try {
            return ResponseEntity.ok(BaseResponse.success(gamInstituteCreditFetchService.inquiryInstituteCredit()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in inquiry gam credits", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.GET_FAILED.getMessage(),ErrorCode.GET_FAILED.getCode()));
        }
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت اعتبار بازارها")
    public ResponseEntity<BaseResponse<List<GamCreditData>>> getAllCredit() {
        try {
            return ResponseEntity.ok(BaseResponse.success(gamInstituteCreditFetchService.getAllCredit()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get gam credits", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.GET_FAILED.getMessage(),ErrorCode.GET_FAILED.getCode()));
        }
    }

    @PostMapping()
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "به روز رسانی اعتبار بازارها")
    public ResponseEntity<BaseResponse<?>> upsertCredit(@RequestBody GamCreditRequest request) {
        try {
            gamCreditUpdateService.upsertCredit(request);
            return ResponseEntity.ok(BaseResponse.success("ثبت با موفقیت انجام شد",null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in update gam credits", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.UPDATE_FAILED.getMessage(),ErrorCode.UPDATE_FAILED.getCode()));
        }
    }
}
