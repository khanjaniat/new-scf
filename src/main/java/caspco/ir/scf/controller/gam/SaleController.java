package caspco.ir.scf.controller.gam;


import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.gam.GamBaseResponse;
import caspco.ir.scf.dto.gam.person.GamCreateSaleRequest;
import caspco.ir.scf.dto.gam.person.GamGetSaleRequest;
import caspco.ir.scf.dto.gam.person.SaleData;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.service.gam.person.service.GamSaleService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.repository.query.Param;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Objects;

@RestController
@RequestMapping("/api/gam/v2/sale")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class SaleController {

    private final GamSaleService gamSaleService;

    @GetMapping
//    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "جستجو/واکشی فروش آخرین سال شخص حقوقی")
    public ResponseEntity<BaseResponse<SaleData>> getSale(@Valid @ModelAttribute GamGetSaleRequest request) {
        try {
            return ResponseEntity.ok(BaseResponse.success(gamSaleService.getSale(request)));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get sale data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.GET_FAILED.getMessage(),ErrorCode.GET_FAILED.getCode()));
        }
    }

    @PostMapping
//    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ایجاد اطلاعات فروش آخرین سال شخص حقوقی")
    public ResponseEntity<BaseResponse<SaleData>> createSale(@Valid @RequestBody GamCreateSaleRequest request) {
        try {
            return ResponseEntity.ok(BaseResponse.success(gamSaleService.createSale(request)));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get sale data", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.UPDATE_FAILED.getMessage(),ErrorCode.UPDATE_FAILED.getCode()));
        }
    }
}
