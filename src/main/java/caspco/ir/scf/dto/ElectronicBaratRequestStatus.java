package caspco.ir.scf.dto;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * وضعیت درخواست صدور برات الکترونیک (طبق جدول سامانه برات الکترونیکی).
 * <p>مقادیر عددی ۱ تا ۹ مطابق مستند؛ کدهای حرفی WRD، WRS، WIS، WS، E، RBR، C، F از متن ارائه‌شده.
 * برای وضعیت ۵ (مختص برات سپامی) در متن کاربر کد حرفی صریح ذکر نشده؛ ثابت {@link #SEPAM_WAITING_DUAL_COMMITMENT}
 * با کد {@code null} و مقدار عددی {@code 5} نگه داشته شده است.</p>
 */
public enum ElectronicBaratRequestStatus {

    /** WRD */
    WAITING_STAMP_TAX_PAYMENT(
            1,
            "WRD",
            "در انتظار پرداخت مالیات حق تمبر",
            "وضعیت درخواست صدور برات پس از فراخوانی وب‌سرویس درخواست."),

    /** WRS */
    WAITING_HOLDER_DESCRIPTIONS(
            2,
            "WRS",
            "در انتظار توضیحات براتگیر",
            "وضعیت درخواست پس از پرداخت مالیات حق تمبر و فراخوانی وب‌سرویس درخواست صدور برات الکترونیک عادی."),

    /** WIS */
    WAITING_HOLDER_COMMITMENT(
            3,
            "WIS",
            "در انتظار اماای براتگیر",
            "وضعیت درخواست پس از فراخوانی وب‌سرویس ثبت توضیحات براتگیر و در صورت پذیرش توسط براتگیر."),

    /** WS */
    WAITING_DRAWEE_COMMITMENT(
            4,
            "WS",
            "در انتظار اماای براتکش",
            "وضعیت درخواست پس از اماای براتگیر."),

    /**
     * وضعیت ۵ — مختص برات سپامی؛ در متن ارائه‌شده کد حرفی یک‌حرفی/سه‌حرفی مشخص نشده.
     */
    SEPAM_WAITING_DUAL_COMMITMENT(
            5,
            null,
            "در انتظار اماای براتگیر و براتکش",
            "وضعیت درخواست پس از فراخوانی وب‌سرویس درخواست صدور برات الکترونیک سپامی (مختص برات سپامی)."),

    /** E */
    EXPIRED(
            6,
            "E",
            "منقضی شده",
            "در صورت گذشتن حداکثر زمانی تعیین‌شده برای فراخوانی سرویس‌های وب‌سرویس ثبت توضیحات براتگیر، "
                    + "وب‌سرویس درج اماا، و در صورت ناموفق بودن پردازش درخواست، خطای مرتبط مطابق جدول فهرست خطاها "
                    + "برگردانده می‌شود؛ درخواست منقضی می‌شود."),

    /** RBR */
    CANCELLED_BY_HOLDER(
            7,
            "RBR",
            "انصراف توسط براتگیر",
            "وضعیت درخواست پس از فراخوانی وب‌سرویس ثبت توضیحات براتگیر و در صورت عدم پذیرش توسط براتگیر."),

    /** C */
    CANCELLED_BY_DRAWEE(
            8,
            "C",
            "انصراف توسط براتکش",
            "وضعیت درخواست پس از فراخوانی وب‌سرویس حذف درخواست توسط براتکش."),

    /** F */
    FINALIZED(
            9,
            "F",
            "نهایی شده",
            "وضعیت درخواست پس از اماای موفق براتگیر و براتکش.");

    private final int value;
    private final String letterCode;
    private final String titleFa;
    private final String descriptionFa;

    ElectronicBaratRequestStatus(int value, String letterCode, String titleFa, String descriptionFa) {
        this.value = value;
        this.letterCode = letterCode;
        this.titleFa = titleFa;
        this.descriptionFa = descriptionFa;
    }


    public int getValue() {
        return value;
    }

   
    public String getLetterCode() {
        return letterCode;
    }

    public String getTitleFa() {
        return titleFa;
    }

    public String getDescriptionFa() {
        return descriptionFa;
    }

    public static Optional<ElectronicBaratRequestStatus> fromValue(int value) {
        return Arrays.stream(values())
                .filter(s -> s.value == value)
                .findFirst();
    }


    public static Optional<ElectronicBaratRequestStatus> fromLetterCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        String c = code.trim().toUpperCase(Locale.ROOT);
        return Arrays.stream(values())
                .filter(s -> s.letterCode != null && s.letterCode.equalsIgnoreCase(c))
                .findFirst();
    }
}
