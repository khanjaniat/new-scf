package caspco.ir.scf.controller;

import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.ProviderBranchRequestDTO;
import caspco.ir.scf.dto.ProviderBranchResponseDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.service.AdminBranchService;
import caspco.ir.scf.service.NotificationService;
import caspco.ir.scf.util.SecurityContextUtil;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

import static caspco.ir.scf.exception.ErrorCode.INVALID_TOKEN;

@RestController
@RequestMapping("/api/user/v1/notification")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
@Validated
public class NotificationController {

    private final NotificationService notificationService;
    private final SecurityContextUtil securityContextUtil;


    @GetMapping("inviteCustomer/{mobile}")
    @PreAuthorize("hasAnyRole('USER')")
    @Operation(summary = "دعوت از مشتریان برای ثبت نام در scf")
    public ResponseEntity<BaseResponse<ProviderBranchResponseDTO>> inviteCustomer(
            @PathVariable String mobile,
            HttpServletRequest request) {
        try {
            Long userId = securityContextUtil.getCurrentUserId(request);
            String userRole = securityContextUtil.getCurrentUserRole(request);

            if (userId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error(INVALID_TOKEN.getMessage(), INVALID_TOKEN.getCode()));
            }

            Long companyId = securityContextUtil.getCurrentCompanyId(request);
            if (companyId == null) {
                return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                        .body(BaseResponse.error("Company ID not found in token", INVALID_TOKEN.getCode()));
            }

            log.info("Adding notification - userId: {}, role: {}, companyId: {}, mobile: {}",
                    userId, userRole, companyId, mobile);

            notificationService.inviteCustomer(mobile, BigDecimal.valueOf(userId), BigDecimal.valueOf(companyId));

            return ResponseEntity.ok(BaseResponse.success("دعوت از مشتری با موفقیت انجام شد", null));
        } catch (BaseException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error aAdding notification", e);
            return ResponseEntity.badRequest()
                    .body(BaseResponse.error("خطا در ثبت دعوت از مشتریان برای ثبت نام"));
        }
    }


}
