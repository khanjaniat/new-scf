package caspco.ir.scf.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;


@Data
public class RealCompanyBusinessDataRequest {
    @NotBlank(message = "نام کسب و کار الزامی می باشد")
    @Size(min = 3, message = "نام کسب و کار حداقل 3 کاراکتر باشد")
    private String businessName;

    @NotBlank(message = "حوزه فعالیت الزامی می باشد")
    @Size(min = 3, message = "حوزه فعالیت حداقل 3 کاراکتر باشد")
    private String areaActivity;

    @NotBlank(message = "شماره حساب الزامی می باشد")
    private String bankAccount;

    @NotBlank(message = "تلفن الزامی می باشد")
    @Size(max = 11, message = "تلفن حداکثر ۱۱ کاراکتر باشد")
    private String phone;

    @Email(message = "فرمت ایمیل نامعتبر است")
    private String email;

    @NotBlank(message = "آدرس الزامی می باشد")
    private String address;

    @NotBlank(message = "کد پستی الزامی می باشد")
    @Size(min = 10, max = 10, message = "کد پستی باید ۱۰ کاراکتر باشد")
    private String postalCode;

    private String website;

    @Size(max = 11, message = "فکس حداکثر ۱۱ کاراکتر باشد")
    private String fax;

    @NotNull(message = "وضعیت مشتری بانکی الزامی می باشد")
    private Boolean isBankCustomer;

    private BigDecimal saleAmount;

    private String stockCode;

    @AssertTrue(message = "شماره حساب: در صورت مشتری بانکی ۱۴ کاراکتر و در غیر این صورت ۲۶ کاراکتر (شبا) باشد")
    private boolean isValidBankAccountLength() {
        if (bankAccount == null || isBankCustomer == null) return true;
        return !isBankCustomer ?  bankAccount.length() == 26 : true;
    }
}

