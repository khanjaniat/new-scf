package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PasswordLoginRequest {
    @NotBlank(message = "Username is required")
    private String username;

    @NotBlank(message = "Password is required")
    private String password;
    
    // Optional: userId for multi-user selection (step 2)
    private BigDecimal userId;
}

