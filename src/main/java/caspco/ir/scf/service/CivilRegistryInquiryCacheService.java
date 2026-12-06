package caspco.ir.scf.service;

import caspco.ir.scf.dto.CivilRegisterResponseDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@Slf4j
public class CivilRegistryInquiryCacheService {

    private static final long INQUIRY_EXPIRY_MINUTES = 180;

    private final ConcurrentHashMap<String, PendingCivilRegistryInquiry> store = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);

    public CivilRegistryInquiryCacheService() {
        scheduler.scheduleAtFixedRate(this::cleanupExpired, 1, 1, TimeUnit.MINUTES);
    }

    public void save(Long userId, String nationalCode, String birthDate, CivilRegisterResponseDTO snapshot) {
        String key = buildKey(userId, nationalCode, birthDate);
        store.put(key, new PendingCivilRegistryInquiry(snapshot, System.currentTimeMillis()));
        log.info("Civil registry inquiry cached userId={} nationalCode={} birthDate={}", userId, nationalCode, birthDate);
    }

    public CivilRegisterResponseDTO getRequired(Long userId, String nationalCode, String birthDate) {
        String key = buildKey(userId, nationalCode, birthDate);
        PendingCivilRegistryInquiry pending = store.get(key);
        if (pending == null) {
            throw new BaseException(
                    "ابتدا استعلام اطلاعات هویتی انجام دهید",
                    ErrorCode.FAIL_INQUIRY_DATA_OK.getCode(),
                    fmt("civilRegistryInquiryCache notFound userId=%s nationalCode=%s birthDate=%s",
                            userId, nationalCode, birthDate));
        }
        if (isExpired(pending)) {
            store.remove(key);
            throw new BaseException(
                    "مهلت استعلام اطلاعات هویتی به پایان رسیده، لطفا مجدد استعلام کنید",
                    ErrorCode.FAIL_INQUIRY_DATA_OK.getCode(),
                    fmt("civilRegistryInquiryCache expired userId=%s nationalCode=%s birthDate=%s",
                            userId, nationalCode, birthDate));
        }
        return pending.snapshot();
    }

    public void remove(Long userId, String nationalCode, String birthDate) {
        store.remove(buildKey(userId, nationalCode, birthDate));
    }

    private void cleanupExpired() {
        long now = System.currentTimeMillis();
        store.entrySet().removeIf(entry -> isExpired(entry.getValue(), now));
    }

    private boolean isExpired(PendingCivilRegistryInquiry pending) {
        return isExpired(pending, System.currentTimeMillis());
    }

    private boolean isExpired(PendingCivilRegistryInquiry pending, long now) {
        return now - pending.createdAt() > INQUIRY_EXPIRY_MINUTES * 60 * 1000;
    }

    private static String buildKey(Long userId, String nationalCode, String birthDate) {
        return userId + "|" + nationalCode + "|" + birthDate;
    }

    private record PendingCivilRegistryInquiry(CivilRegisterResponseDTO snapshot, long createdAt) {
    }
}
