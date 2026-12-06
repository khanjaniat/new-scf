package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class CreateBranchUserRequest {

    private static final BigDecimal DEFAULT_BRANCH_ID = BigDecimal.ONE;

    @NotBlank(message = "نام کابری اجباری است")
    @Size(max = 100, message = "نام کاربری حداکثر ۱۰۰ کاراکتر باشد")
    private String username;

    @NotBlank(message = "کلمه عبور الزامی است")
    @Size(min = 6, max = 100, message = "کلمه عبور باید بین ۶ تا ۱۰۰ کاراکتر باشد")
    private String password;

    @NotBlank(message = "شماره موبایل الزامی است")
    @Size(max = 20, message = "شماره موبایل حداکثر ۲۰ کاراکتر باشد")
    private String mobile;

    @NotBlank(message = "کد ملی کاربر الزامی است")
    @Size(min = 10, max = 10, message = "کد ملی باید ۱۰ رقم باشد")
    private String nationalCode;

    @NotBlank(message = "نام کاربر الزامی است")
    @Size(max = 150, message = "نام کاربر حداکثر ۱۵۰ کاراکتر باشد")
    private String name;

    @NotBlank(message = "نام خانوادگی کاربر الزامی است")
    @Size(max = 150, message = "نام خانوادگی حداکثر ۱۵۰ کاراکتر باشد")
    private String family;


    @Positive(message = "شناسه شعبه باید بزرگتر از صفر باشد")
    private BigDecimal branchId = DEFAULT_BRANCH_ID;

    public void setBranchId(BigDecimal branchId) {
        this.branchId = branchId != null ? branchId : DEFAULT_BRANCH_ID;
    }

}
