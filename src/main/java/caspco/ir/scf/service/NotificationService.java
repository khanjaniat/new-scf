package caspco.ir.scf.service;


import caspco.ir.scf.dto.CompanyType;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.Company;
import caspco.ir.scf.model.FinancingRequests;
import caspco.ir.scf.model.Notification;
import caspco.ir.scf.model.User;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.CompanyRepository;
import caspco.ir.scf.repository.FinancingRequestsRepository;
import caspco.ir.scf.repository.NotificationRepository;
import caspco.ir.scf.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static caspco.ir.scf.exception.ErrorCode.*;
import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {

    private static final BigDecimal INVITE_NOTIFICATION_TYPE = BigDecimal.valueOf(2);
    private static final int INVITE_EXPIRE_MINUTES = 30;


    private final NotificationRepository notificationRepository;
    private final CompanyRepository companyRepository;
    private final UserRepository userRepository;
    private final ScfParamService scfParamService;
    private final FinancingRequestsRepository financingRequestsRepository;

    @Transactional
    public void inviteCustomer(String mobile, BigDecimal userId, BigDecimal inviterCompanyId) {
        if (mobile == null || mobile.isBlank()) {
            throw new BaseException(INVALID_REQUEST.getMessage(), INVALID_REQUEST.getCode(),
                    fmt("inviteCustomer mobile blank companyId=%s userId=%s", inviterCompanyId, userId));
        }

        String normalizedMobile = mobile.trim();

        if (userRepository.existsByMobile(normalizedMobile)) {
            throw new BaseException(MOBILE_ALREADY_EXISTS.getMessage(), MOBILE_ALREADY_EXISTS.getCode(),
                    fmt("inviteCustomer mobile already registered mobile=%s companyId=%s", normalizedMobile, inviterCompanyId));
        }

        Company company = companyRepository.findById(inviterCompanyId)
                .orElseThrow(() -> new BaseException(ERROR_COMPANY_NOT_FOUND_ERROR.getMessage(),
                        ERROR_COMPANY_NOT_FOUND_ERROR.getCode(),
                        fmt("inviteCustomer companyId=%s", inviterCompanyId)));


        long todayInviteCount = notificationRepository.countTodayNotificationsByMobile(mobile);
        int maxCounts = Integer.parseInt(scfParamService.getParamValue("INVITECUSTOMER.DAILY.COUNT"));
        if (todayInviteCount >= maxCounts) {
            throw new BaseException(INVITE_CUSTOMER_DAILY_LIMIT_EXCEEDED.getMessage(),
                    INVITE_CUSTOMER_DAILY_LIMIT_EXCEEDED.getCode(),
                    fmt("inviteCustomer dailyLimit companyId=%s count=%s max=%s",
                            inviterCompanyId, todayInviteCount, maxCounts));
        }

        String message = scfParamService.getParamValue("INVITECUSTOMER");

        queueSms(normalizedMobile, message, "ثبت نام", company, null);
        log.info("Invite notification created for mobile: {}, inviter company: {}, message: {}",
                normalizedMobile, inviterCompanyId, message);
    }

    @Transactional
    public void notifySellerOnWorkflowStep(BigDecimal financingRequestsId, WorkflowStep nextStep) {
        if (nextStep == null || nextStep.getStepCode() == null || nextStep.getStepCode().isBlank()) {
            return;
        }

        String message = scfParamService.getParamValue(nextStep.getStepCode());
        if (message == null || message.isBlank()) {
            return;
        }

        FinancingRequests financingRequest = financingRequestsRepository.findById(financingRequestsId)
                .orElse(null);
        if (financingRequest == null) {
            log.warn("notifySellerOnWorkflowStep: financing request not found id={}", financingRequestsId);
            return;
        }

        Company sellerCompany = financingRequest.getBeneficiaryCompany();
        if (sellerCompany == null && financingRequest.getBeneficiaryCompanyId() != null) {
            sellerCompany = companyRepository.findById(financingRequest.getBeneficiaryCompanyId()).orElse(null);
        }
        if (sellerCompany == null) {
            log.warn("notifySellerOnWorkflowStep: beneficiary company not found financingRequestId={}",
                    financingRequestsId);
            return;
        }

        String sellerMobile = resolveSellerMobile(sellerCompany);
        if (sellerMobile == null || sellerMobile.isBlank()) {
            log.warn("notifySellerOnWorkflowStep: seller mobile not found financingRequestId={} companyId={}",
                    financingRequestsId, sellerCompany.getCompanyId());
            return;
        }

        queueSms(sellerMobile.trim(), message, resolveStepTitle(nextStep), sellerCompany, null);
        log.info("Seller workflow notification queued financingRequestId={} step={} companyId={}",
                financingRequestsId, nextStep.getStepCode(), sellerCompany.getCompanyId());
    }

    private void queueSms(String mobile, String message, String title, Company company, BigDecimal userId) {
        Notification notification = Notification.builder()
                .type(INVITE_NOTIFICATION_TYPE)
                .message(message)
                .title(title)
                .mobile(mobile)
                .isSend(BigDecimal.ZERO)
                .isEnable(BigDecimal.ONE)
                .companyId(company.getCompanyId())
                .company(company)
                .expireTime(LocalDateTime.now().plusMinutes(INVITE_EXPIRE_MINUTES))
                .createDate(LocalDateTime.now())
                .userId(userId)
                .build();

        notificationRepository.save(notification);
    }

    private String resolveSellerMobile(Company sellerCompany) {
        if (sellerCompany.getCompanyType() != null
                && sellerCompany.getCompanyType().getDbValue() == CompanyType.REAL.getDbValue()) {
            Optional<User> sellerUser = userRepository.findByCompanyIdAndNationalCode(
                    sellerCompany.getCompanyId(), sellerCompany.getNationalId());
            if (sellerUser.isEmpty()) {
                sellerUser = userRepository.findFirstByCompanyIdOrderByUserIdAsc(sellerCompany.getCompanyId());
            }
            return sellerUser.map(User::getMobile).orElse(null);
        }
        return sellerCompany.getPhone();
    }

    private String resolveStepTitle(WorkflowStep step) {
        if (step.getStepNameForUser() != null && !step.getStepNameForUser().isBlank()) {
            return step.getStepNameForUser().trim();
        }
        if (step.getStepName() != null && !step.getStepName().isBlank()) {
            return step.getStepName().trim();
        }
        return step.getStepCode();
    }
}
