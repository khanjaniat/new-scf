package caspco.ir.scf.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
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
public class ContractSignWithDastinehStepTowDto {

    private static final int MAX_CERTIFICATE_CHARS = Integer.MAX_VALUE;
    private static final int MAX_SIGN_CHARS = Integer.MAX_VALUE;
    private static final int MAX_DIGEST_CHARS = 500_000;
    private static final int MAX_OWN_NAME_CHARS = 5_000;


    private static final String FORMATTED_TIMESTAMP_REGEX =
            "^\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}\\.\\d{1,3}Z$";

    @NotNull(message = "شناسه درخواست تامین مالی الزامی میباشد")
    @Positive(message = "شناسه درخواست تامین مالی باید بزرگتر از صفر باشد")
    private BigDecimal financingRequestsId;

    @NotBlank(message = "امضای دیجیتال الزامی میباشد")
    @Size(min = 50, max = MAX_SIGN_CHARS, message = "طول داده امضا بیش از حد مجاز است")
    private String sign;

    @NotBlank(message = "کد ملی امضاکننده الزامی میباشد")
    @Pattern(regexp = "^\\d{10,11}$", message = "شناسه ملی شرکت (11 رقم) یا حقیقی (10 رقم) باید به‌صورت عددی وارد شود")
    private String signatureNationalCode;

    @NotBlank(message = "زمان  الزامی میباشد")
//    @Pattern(regexp = FORMATTED_TIMESTAMP_REGEX, message = "فرمت زمان نامعتبر است (مثال 2026-05-09T12:34:56.100Z)")
    private String formattedTimestamp;

    @NotBlank(message = "نام فیلد امضا الزامی میباشد")
    @Size(min = 10, max = MAX_OWN_NAME_CHARS, message = "طول نام فیلد امضا بیش از حد مجاز است")
    private String ownName;

    @NotBlank(message = "چکیده الزامی میباشد")
    @Size(min = 50, max = MAX_DIGEST_CHARS, message = "طول چکیده بیش از حد مجاز است")
    private String digest;

    @NotBlank(message = "گواهی امضا الزامی میباشد")
    @Size(min = 50, max = MAX_CERTIFICATE_CHARS, message = "طول گواهی امضا بیش از حد مجاز است")
    private String certificate;
}
