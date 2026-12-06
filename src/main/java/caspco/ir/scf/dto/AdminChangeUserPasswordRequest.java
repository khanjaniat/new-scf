package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonIgnore;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class AdminChangeUserPasswordRequest {

    @NotNull(message = "شناسه کاربر نمی تواند خالی باشد")
    private BigDecimal userId;

    @NotBlank(message = "پسورد جدید نمی تواند خالی باشد")
    @Size(min = 8, max = 100, message = "پسورد باید بین 8 تا 100 کاراکتر باشد")
    @Pattern(
            regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d).{8,100}$",
            message = "پسورد باید حداقل شامل یک حرف بزرگ، یک حرف کوچک و یک عدد باشد")
    private String newPassword;

    @NotBlank(message = "تکرار پسورد جدید نمی تواند خالی باشد")
    @Size(min = 8, max = 100, message = "تکرار پسورد باید بین 8 تا 100 کاراکتر باشد")
    private String confirmPassword;


    @JsonIgnore
    @Schema(hidden = true)
    @AssertTrue(message = "پسورد و تکرار پسورد باید یکسان باشند")
    public boolean isPasswordConfirmed() {
        if (newPassword == null || confirmPassword == null) {
            return false;
        }
        return newPassword.equals(confirmPassword);
    }
}
