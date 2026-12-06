package caspco.ir.scf.dto;

import java.util.Arrays;

/**
 * Shaparak IEC / PEC web service response codes ({@code status} in {@link IECTransactionResponseDto}).
 */
public enum IecTransactionStatus {

    SUCCESS("00",
            "عمليات با موفقيت انجام شد (عمليات مي‌تواند درخواست تراکنش، درخواست تاييد تراکنش و يا درخواست لغو تراکنش باشد)."),

    AMOUNT_OUT_OF_RANGE("9102", "مبلغ تراکنش بيشتر و يا کمتر از حد مجاز است."),

    SPLIT_INACTIVE_FOR_MERCHANT("9105", "تقسيم وجه براي پذيرنده غير فعال است."),

    CARDHOLDER_CANCELLED("9201", "دارنده کارت (مشتري) از پرداخت انصراف داده است."),

    INVALID_TRANSACTION_NUMBER("9214", "شماره تراکنش معتبر نيست (تراکنش مورد نظر پيدا نشد)."),

    TRANSACTION_CYCLE_VIOLATION("9215",
            "چرخه تراکنش نقض شده است (به عنوان مثال زماني که بخواهيد قبل از انجام پرداخت، تراکنش را تاييد کنيد با اين خطا مواجه مي‌شويد)."),

    TRANSACTION_MISMATCH("9217", "تراکنش داراي مغايرت است."),

    TRANSACTION_TIME_EXPIRED("9219", "زمان انجام تراکنش به پايان رسيده و تراکنش لغو شده است."),

    ALREADY_CANCELLED("9220", "تراکنش قبلا لغو شده است."),

    ALREADY_COMPLETED("9221",
            "تراکنش قبلا با موفقيت انجام شده (زماني که بعد از تاي يد تراکنش بخواهيد تراکنش را لغو کنيد با اين خطا مواجه مي‌شويد)."),

    CONCURRENT_ACCESS("9222", "دسترسي هم‌زمان به تراکنش."),

    UNEXPECTED_ERROR("9223", "خطاي غير منتظره."),

    BILL_ALREADY_PAID_9224("9224", "قبض قبلا پرداخت شده است."),

    BILL_ALREADY_PAID_94("94", "قبض قبلا پرداخت شده است."),

    DIGITAL_SIGNATURE_MISMATCH("9301", "درخواست با امضاي ديجيتال مطابقت ندارد."),

    UNAUTHORIZED_ACCESS("9302", "دسترسي غير مجاز."),

    NO_RESPONSE_FROM_PAYMENT_NETWORK("9501", "از شبکه پرداخت پاسخي دريافت نشد."),

    INVALID_INPUT_PARAMETERS("9601",
            "پارامترهاي ورودي درست نيستند (پارامترهاي ورودي وب‌سرويسي که صدا مي‌زنيد را بررسي کنيد).");

    private final String code;
    private final String message;

    IecTransactionStatus(String code, String message) {
        this.code = code;
        this.message = message;
    }

    public String getCode() {
        return code;
    }

    public String getMessage() {
        return message;
    }


    public static String messageFor(String status) {
        if (status == null || status.isBlank()) {
            return UNKNOWN_STATUS_MESSAGE;
        }
        String c = status.trim();
        return Arrays.stream(values())
                .filter(v -> c.equals(v.code))
                .findFirst()
                .map(IecTransactionStatus::getMessage)
                .orElse(UNKNOWN_CODE_MESSAGE_PREFIX + c);
    }

    public static boolean isSuccess(String status) {
        if (status == null) {
            return false;
        }
        String s = status.trim();
        return "00".equals(s) || "0".equals(s);
    }

    private static final String UNKNOWN_STATUS_MESSAGE = "کد پاسخ دريافت نشد يا خالي است.";
    private static final String UNKNOWN_CODE_MESSAGE_PREFIX = "عمليات ناموفق — هر کد پاسخ ديگري به عنوان ناموفق تلقي مي‌شود. کد: ";
}
