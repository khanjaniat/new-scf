package caspco.ir.scf.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class CompleteRegistrationRequest {
    
    @NotBlank(message = "Mobile is required")
    @Pattern(regexp = "^09\\d{9}$", message = "Mobile must be a valid Iranian mobile number (09xxxxxxxxx)")
    private String mobile;
    
    @NotBlank(message = "Username is required")
    @Pattern(regexp = "^[a-zA-Z0-9_]{3,50}$", message = "Username must be 3-50 characters and contain only letters, numbers, and underscores")
    private String username;
    
    @NotBlank(message = "Password is required")
    @Pattern(regexp = "^.{6,}$", message = "Password must be at least 6 characters")
    private String password;
    
    @NotNull(message = "Company data is required")
    @Valid
    private CompanyData company;
    
    @Data
    public static class CompanyData {
        @NotBlank(message = "Company name is required")
        private String name;
        
        private String enName;
        
        @NotBlank(message = "National ID is required")
        @Pattern(regexp = "^\\d{10}$", message = "National ID must be 10 digits")
        private String nationalId;
        
        private String economicCode;
        
        private String phone;
        
        private String email;
        
        private String address;
        
        private String city;
        
        private String province;
        
        private String registrationNumber;
        
        private Integer companyType; // 0 or 1
    }
}

