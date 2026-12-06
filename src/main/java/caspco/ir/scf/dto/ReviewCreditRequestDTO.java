package caspco.ir.scf.dto;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReviewCreditRequestDTO {

    private static final String SHAMSI_DATE_REGEX = "^\\s*\\d{4}/\\d{2}/\\d{2}\\s*$";
    private static final java.util.regex.Pattern SHAMSI_DATE = java.util.regex.Pattern.compile(SHAMSI_DATE_REGEX);
    private static final BigDecimal MIN_APPROVED_LIMIT = new BigDecimal("1000");

    @NotNull(message = "وضعیت موفقیت الزامی میباشد")
    private Boolean isSuccess;

    @NotNull(message = "شناسه درخواست اعتباری الزامی میباشد")
    @Positive(message = "شناسه درخواست اعتباری باید بزرگتر از صفر باشد")
    private BigDecimal creditRequestId;

    private BigDecimal totalLimitAmount;

    @Size(max = 4000, message = "متن خطا بیش از حد مجاز است")
    private String errorText;

    private String startDate;

    private String endDate;

    private String creditApprovalDate;

    @Size(max = 200, message = "شماره مصوبه بیش از حد مجاز است")
    private String creditApprovalNo;

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private static boolean isShamsiDate(String value) {
        return value != null && SHAMSI_DATE.matcher(value).matches();
    }

    private static boolean isValidApprovedAmount(BigDecimal amount) {
        if (amount == null || amount.compareTo(MIN_APPROVED_LIMIT) < 0) {
            return false;
        }
        if (amount.scale() > 0) {
            return false;
        }
        return amount.toBigInteger().toString().length() <= 15;
    }

    @AssertTrue(message = "در صورت عدم تایید، متن خطا الزامی است")
    private boolean isValidErrorText() {
        if (isSuccess == null) {
            return true;
        }
        if (!isSuccess) {
            return !isBlank(errorText);
        }
        return true;
    }

    @AssertTrue(message = "در صورت تایید، مبلغ تایید شده حد اعتباری، تاریخ شروع و تاریخ پایان الزامی است و تاریخ‌ها باید به صورت سال/ماه/روز باشند")
    private boolean isValidSuccessFields() {
        if (isSuccess == null || !isSuccess) {
            return true;
        }
        if (!isValidApprovedAmount(totalLimitAmount)) {
            return false;
        }
        return isShamsiDate(startDate) && isShamsiDate(endDate);
    }

    @AssertTrue(message = "در صورت تایید، تاریخ تایید مصوبه و شماره تایید مصوبه الزامی است و تاریخ باید به صورت سال/ماه/روز باشد")
    private boolean isValidCreditApprovalFields() {
        if (isSuccess == null || !isSuccess) {
            return true;
        }
        if (isBlank(creditApprovalNo)) {
            return false;
        }
        return isShamsiDate(creditApprovalDate);
    }
}
