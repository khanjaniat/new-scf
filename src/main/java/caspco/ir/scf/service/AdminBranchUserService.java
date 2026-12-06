package caspco.ir.scf.service;

import caspco.ir.scf.dto.BranchUserCreatedResponseDTO;
import caspco.ir.scf.dto.CreateBranchUserRequest;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.User;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.UserRepository;
import caspco.ir.scf.util.Role;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminBranchUserService {

    private final UserRepository userRepository;
    private final CompanyRepository companyRepository;
    private final PasswordEncoder passwordEncoder;


    @Transactional
    public BranchUserCreatedResponseDTO createBranchUser(CreateBranchUserRequest request, BigDecimal companyId) {
        String username = request.getUsername().trim();
        String mobile = request.getMobile().trim();
        String nationalCode = request.getNationalCode().trim();

        Company company = companyRepository.findById(companyId)
                .orElseThrow(() -> new BaseException("شرکت یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("createBranchUser companyId=%s", companyId)));

        if (company.getIsProvider() != 1) {
            throw new BaseException("فقط برای شرکت تامین‌کننده می‌توان کاربر شعبه ایجاد کرد", ErrorCode.USER_CREATION_NOT_ALLOWED.getCode(),
                    fmt("createBranchUser companyId=%s isProvider=%s", companyId, company.getIsProvider()));
        }

        if (userRepository.existsByUsernameAndCompanyId(username, companyId)) {
            throw new BaseException(ErrorCode.USERNAME_ALREADY_EXISTS.getMessage(), ErrorCode.USERNAME_ALREADY_EXISTS.getCode(),
                    fmt("createBranchUser username=%s companyId=%s", username, companyId));
        }

        if (userRepository.existsByMobileAndCompanyId(mobile, companyId)) {
            throw new BaseException(ErrorCode.MOBILE_ALREADY_EXISTS.getMessage(), ErrorCode.MOBILE_ALREADY_EXISTS.getCode(),
                    fmt("createBranchUser mobile=%s companyId=%s", mobile, companyId));
        }

        if (userRepository.existsByCompanyIdAndNationalCode(companyId, nationalCode)) {
            throw new BaseException(ErrorCode.NATIONAL_ID_ALREADY_EXISTS.getMessage(), ErrorCode.NATIONAL_ID_ALREADY_EXISTS.getCode(),
                    fmt("createBranchUser nationalCode=%s companyId=%s", nationalCode, companyId));
        }

        User user = User.builder()
                .username(username)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .passwordAlgo("BCrypt")
                .mobile(mobile)
                .nationalCode(nationalCode)
                .name(request.getName().trim())
                .family(request.getFamily().trim())
                .company(company)
                .roleId(BigDecimal.valueOf(Role.getRoleId(Role.BRANCH)))
                .isActive(BigDecimal.ONE)
                .isLocked(BigDecimal.ZERO)
                .failedAttempts(BigDecimal.ZERO)
                .isSignature(BigDecimal.ZERO)
                .creatDate(LocalDateTime.now())
                .modifyDate(LocalDateTime.now())
                .isComplete(BigDecimal.ZERO)
                .activeMenu(BigDecimal.ZERO)
                .forceChangePassword(BigDecimal.ONE)
                .branchId(request.getBranchId())
                .build();

        User saved = userRepository.save(user);
        log.info("Branch user created userId: {} username: {} companyId: {}", saved.getUserId(), username, companyId);

        return BranchUserCreatedResponseDTO.builder()
                .userId(saved.getUserId())
                .username(saved.getUsername())
                .mobile(saved.getMobile())
                .nationalCode(saved.getNationalCode())
                .name(saved.getName())
                .family(saved.getFamily())
                .companyId(companyId)
                .roleId(saved.getRoleId())
                .build();
    }

    @Transactional
    public void changeUserPassword(BigDecimal targetUserId, String newPassword, BigDecimal companyId, String userRole) {
        if (targetUserId == null || newPassword == null || newPassword.isBlank() || companyId == null) {
            throw new BaseException(ErrorCode.REQUEST_NOT_VALID.getMessage(), ErrorCode.REQUEST_NOT_VALID.getCode(),
                    fmt("changeUserPassword targetUserId=%s companyId=%s passwordBlank=%s",
                            targetUserId, companyId, newPassword == null || newPassword.isBlank()));
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BaseException("کاربر یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("changeUserPassword targetUserId=%s", targetUserId)));

        if (user.getCompany() == null || user.getCompany().getCompanyId() == null
                || user.getCompany().getCompanyId().compareTo(companyId) != 0) {
            throw new BaseException("تغییر رمز عبور این کاربر برای شرکت جاری مجاز نیست", ErrorCode.FORBIDDEN_CHANGE.getCode(),
                    fmt("changeUserPassword targetUserId=%s tokenCompanyId=%s userCompanyId=%s userRole=%s",
                            targetUserId, companyId,
                            user.getCompany() != null ? user.getCompany().getCompanyId() : null, userRole));
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword.trim()));
        user.setModifyDate(LocalDateTime.now());
        user.setFailedAttempts(BigDecimal.ZERO);
        user.setIsLocked(BigDecimal.ZERO);

        if ("ADMIN".equals(userRole) && user.getRoleId().compareTo(BigDecimal.ONE) != 0) {
            user.setForceChangePassword(BigDecimal.ONE);
        } else {
            user.setForceChangePassword(BigDecimal.ZERO);
        }
        userRepository.save(user);

        log.info("Admin changed password for userId: {} companyId: {}",
                targetUserId, companyId);
    }

    @Transactional
    public void disableBranchUser(BigDecimal targetUserId, BigDecimal companyId) {
        if (targetUserId == null || companyId == null) {
            throw new BaseException(ErrorCode.REQUEST_NOT_VALID.getMessage(), ErrorCode.REQUEST_NOT_VALID.getCode(),
                    fmt("disableBranchUser targetUserId=%s companyId=%s", targetUserId, companyId));
        }

        User user = userRepository.findById(targetUserId)
                .orElseThrow(() -> new BaseException("کاربر یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("disableBranchUser targetUserId=%s", targetUserId)));

        if (user.getCompany() == null || user.getCompany().getCompanyId() == null
                || user.getCompany().getCompanyId().compareTo(companyId) != 0) {
            throw new BaseException("غیرفعال‌سازی این کاربر برای شرکت جاری مجاز نیست", ErrorCode.DEACTIVATION_NOT_ALLOWED_FOR_COMPANY.getCode(),
                    fmt("disableBranchUser targetUserId=%s tokenCompanyId=%s userCompanyId=%s",
                            targetUserId, companyId,
                            user.getCompany() != null ? user.getCompany().getCompanyId() : null));
        }

        BigDecimal branchRoleId = BigDecimal.valueOf(Role.getRoleId(Role.BRANCH));
        if (user.getRoleId() == null || user.getRoleId().compareTo(branchRoleId) != 0) {
            throw new BaseException("فقط کاربران نقش شعبه را می‌توان غیرفعال کرد", ErrorCode.DEACTIVATION_NOT_ALLOWED.getCode(),
                    fmt("disableBranchUser targetUserId=%s roleId=%s", targetUserId, user.getRoleId()));
        }

        user.setIsActive(BigDecimal.ZERO);
        user.setModifyDate(LocalDateTime.now());
        userRepository.save(user);

        log.info("Branch user disabled userId: {} companyId: {}", targetUserId, companyId);
    }
}
