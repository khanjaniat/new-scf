package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefreshTokenRequest {

    @NotBlank(message = "توکن تازه‌سازی الزامی میباشد")
    @Size(max = 1024, message = "طول توکن تازه‌سازی نامعتبر است")
//    @Pattern(
//            regexp = "^[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+\\.[A-Za-z0-9_-]+$",
//            message = "فرمت توکن تازه‌سازی نامعتبر است")
    private String refreshToken;
}
