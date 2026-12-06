package caspco.ir.scf.dto.system;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DiscountInquiryRowDTO {

    /** کد تنزیل */
    private String transferSepamCode;
    /** مبلغ تسویه با مشتری */
    private BigDecimal settlementAmount;
    /** تاریخ نهایی شدن تنزیل */
    private LocalDateTime transferConfirmDate;
    /** کد سپام برات اصلی */
    private String primarySepamCode;
    /** تاریخ میلادی سررسید برات اصلی */
    private Date primaryDueDate;
    /** تاریخ شمسی سررسید برات اصلی */
    private String primaryDuePdate;
    /** مبلغ باقی‌مانده از برات اصلی */
    private BigDecimal primaryRemainingAmount;
    /** مبلغ کل برات اصلی */
    private BigDecimal primaryOriginalAmount;
    /** کد ملی یا اقتصادی ذینفع */
    private String nationalId;
    /** نام ذینفع */
    private String name;
    /** شماره شبا ذینفع */
    private String iban;
    /** شماره مشتری ذینفع */
    private BigDecimal cif;
    /** کد شهاب ذینفع */
    private String shahabCode;
    /** وضعیت برات */
    private BigDecimal status;
    /** نام وضعیت برات */
    private String financingRequestsStatusName;
    /** نوع درخواست */
    private String creditTypeName;
    /** شناسه نوع درخواست */
    private BigDecimal creditTypeId;
    /** کد ملی یا اقتصادی خریدار */
    private String buyerNationalId;
    /** نام خریدار */
    private String buyerName;
    private BigDecimal financingRequestsId;
    private BigDecimal financingAllocationsId;
}
