package caspco.ir.scf.controller.gam;


import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.gam.symbol.*;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.gam.ESymbol;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolCreationService;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolDeletionService;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolRetrievalService;
import caspco.ir.scf.service.gam.symbol.service.GamSymbolUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/gam/v2/symbol")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class SymbolController {

    private final GamSymbolCreationService gamSymbolCreationService;
    private final GamSymbolUpdateService gamSymbolUpdateService;
    private final GamSymbolRetrievalService gamSymbolRetrievalService;
    private final GamSymbolDeletionService gamSymbolDeletionService;

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "ایجاد نماد")
    public ResponseEntity<?> createSymbol(@Valid @RequestBody GamCreateSymbolRequest request) {
        try {
            if (Objects.isNull(gamSymbolCreationService.createSymbol(request))) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(BaseResponse.error(ErrorCode.SYMBOL_CREATION_FAILED.getMessage()));
            }
            return ResponseEntity.ok(BaseResponse.success("نماد ایجاد شد", null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in symbol creation", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.SYMBOL_CREATION_FAILED.getMessage(),ErrorCode.SYMBOL_CREATION_FAILED.getCode()));
        }
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "بروزرسانی نماد")
    public ResponseEntity<?> updateSymbol(@PathVariable("id") Long symbolId, @Valid @RequestBody GamUpdateSymbolRequest request) {
        try {
            if (gamSymbolUpdateService.updateSymbol(symbolId,request)) {
                return ResponseEntity.ok(BaseResponse.success("بروز رسانی انجام شد", null));
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(BaseResponse.error(ErrorCode.UPDATE_FAILED.getMessage()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in delete symbol", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.SYMBOL_DELETE_FAILED.getMessage(),ErrorCode.SYMBOL_DELETE_FAILED.getCode()));
        }
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "جستجوی نماد")
    public ResponseEntity<BaseResponse<List<GamGetSymbolResponse>>> getSymbol() {
        try {
            List<GamGetSymbolResponse> getSymbolResponseList = gamSymbolRetrievalService.getSymbol();

            return ResponseEntity.ok(BaseResponse.success(getSymbolResponseList));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get symbol", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.SYMBOL_Get_FAILED.getMessage(),ErrorCode.SYMBOL_Get_FAILED.getCode()));
        }
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "حذف نماد")
    public ResponseEntity<?> deleteSymbol(@PathVariable("id") Long symbolId) {
        try {
            if (gamSymbolDeletionService.deleteSymbol(symbolId)) {
                return ResponseEntity.ok(BaseResponse.success("نماد حذف شد", null));
            }
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(BaseResponse.error(ErrorCode.SYMBOL_DELETE_FAILED.getMessage()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in delete symbol", e);

            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("Failed to delete symbol"));
        }
    }

    @GetMapping("/getValidSymbol")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "جستجوی نماد معتبر")
    public ResponseEntity<BaseResponse<GamGetSymbolResponse>> getValidSymbol(@Valid @ModelAttribute GamGetSymbolRequest request) {
        try {
            ESymbol eSymbol = gamSymbolRetrievalService.getValidSymbol(request.getSymbolType(),request.getMaturityDate(),request.getRequestedSecuritiesCount());

            return ResponseEntity.ok(BaseResponse.success(GamGetSymbolResponse.builder().symbolId(eSymbol.getSymbolId()).symbol(eSymbol.getSymbol()).build()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get symbol", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.SYMBOL_Get_FAILED.getMessage(),ErrorCode.SYMBOL_Get_FAILED.getCode()));
        }
    }

    @GetMapping("/types")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "دریافت انواع نماد")
    public ResponseEntity<BaseResponse<List<SymbolTypeData>>> getSymbolTypes() {
        try {
            return ResponseEntity.ok(BaseResponse.success(gamSymbolRetrievalService.getAllSymbolTypes()));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("error in get symbol types", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error(ErrorCode.SYMBOL_Get_FAILED.getMessage(),ErrorCode.SYMBOL_Get_FAILED.getCode()));
        }
    }
}
