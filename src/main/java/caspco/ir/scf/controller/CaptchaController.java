package caspco.ir.scf.controller;

import caspco.ir.scf.dto.BaseResponse;
import caspco.ir.scf.dto.CaptchaResponseDTO;
import caspco.ir.scf.service.CaptchaService;
import caspco.ir.scf.service.CaptchaService.CaptchaResponse;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static caspco.ir.scf.exception.ErrorCode.CAPTCHA_OK;

@RestController
@RequestMapping("/api/captcha/v1")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin("*")
public class CaptchaController {

    private final CaptchaService captchaService;


    @GetMapping("/generate")
    @Operation(summary = "ایجاد کد کپچا")
    public ResponseEntity<BaseResponse<CaptchaResponseDTO>> generateCaptcha() {
        log.info("Generating new captcha");
        CaptchaResponse captchaResponse = captchaService.generateCaptcha();

        CaptchaResponseDTO responseDTO = CaptchaResponseDTO.builder()
                .captchaId(captchaResponse.getCaptchaId())
                .imageBase64(captchaResponse.getImageBase64())
                .build();

        return ResponseEntity.ok(BaseResponse.success(CAPTCHA_OK.getMessage(), responseDTO));
    }
}

