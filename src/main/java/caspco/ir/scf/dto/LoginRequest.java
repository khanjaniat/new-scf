package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class LoginRequest {
    @NotBlank(message = "Username is required")
    private String username;

    private String password; // Optional if using OTP
    private String otp; // Optional if using password
}

