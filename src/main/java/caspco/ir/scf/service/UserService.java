package caspco.ir.scf.service;

import caspco.ir.scf.dto.CityDTO;
import caspco.ir.scf.dto.CompanySignatureResponseDTO;
import caspco.ir.scf.dto.NotificationDTO;
import caspco.ir.scf.dto.ProvinceDTO;
import caspco.ir.scf.dto.UserCompleteDTO;
import caspco.ir.scf.exception.AuthenticationException;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.*;
import caspco.ir.scf.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.ERROR_COMPANY_NOT_FOUND_ERROR;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;
    private final ProvinceRepository provinceRepository;
    private final CityRepository cityRepository;
    private final CompanyRepository companyRepository;

    private final CompanySignatureRepository companySignatureRepository;
    private final NotificationRepository notificationRepository;

    @Transactional(readOnly = true)
    public UserCompleteDTO getCompleteUserData(String username) {
        log.info("Fetching complete user data for username: {}", username);

        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> {
                    log.warn("User not found: {}", username);
                    return new AuthenticationException(ErrorCode.USER_NOT_FOUND);
                });

        List<Notification> notifications = Collections.emptyList();
        if (user.getCompanyId() != null && user.getUserId() != null) {
            notifications = notificationRepository.findActiveNotificationsForUser(
                    user.getCompanyId(),
                    user.getUserId(),
                    BigDecimal.ONE,
                    LocalDateTime.now());
        }
        return buildUserCompleteDTO(user, notifications);
    }

    @Transactional(readOnly = true)
    public UserCompleteDTO getCompleteUserDataById(Long userId) {
        log.info("Fetching complete user data for userId: {}", userId);

        BigDecimal userIdBigDecimal = BigDecimal.valueOf(userId);
        User user = userRepository.findById(userIdBigDecimal)
                .orElseThrow(() -> {
                    log.warn("User not found with userId: {}", userId);
                    return new AuthenticationException(ErrorCode.USER_NOT_FOUND);
                });

        List<Notification> notifications = Collections.emptyList();
        if (user.getCompanyId() != null) {
            notifications = notificationRepository.findActiveNotificationsForUser(
                    user.getCompanyId(),
                    userIdBigDecimal,
                    BigDecimal.ONE,
                    LocalDateTime.now());
        }

        return buildUserCompleteDTO(user, notifications);
    }

    @Transactional(readOnly = true)
    public void activeMenu(Long userId, BigDecimal allowMenuTree) {
        log.info("Fetching complete user data for userId: {}", userId);

        BigDecimal userIdBigDecimal = BigDecimal.valueOf(userId);
        User user = userRepository.findById(userIdBigDecimal)
                .orElseThrow(() -> {
                    log.warn("User not found with userId: {}", userId);
                    return new AuthenticationException(ErrorCode.USER_NOT_FOUND);
                });


        user.setActiveMenu(allowMenuTree);

        userRepository.saveAndFlush(user);

    }

    @Transactional(readOnly = true)
    public List<CompanySignatureResponseDTO> getSignatureDataById(Long companyId) {
        log.info("Fetching company signatures for companyId: {}", companyId);

        BigDecimal companyIdBigDecimal = BigDecimal.valueOf(companyId);
        List<CompanySignature> allByCompanyId = companySignatureRepository.findAllByCompanyId(companyIdBigDecimal);

        return buildCompanySignatureResponseDTO(allByCompanyId);
    }

    @Transactional(readOnly = true)
    public List<String> getSignatureDistinctNationalCodes(Long companyId) {
        log.info("Fetching distinct signature national codes for companyId: {}", companyId);

        List<String> codes = companySignatureRepository.findDistinctNationalCodesByCompanyId(
                BigDecimal.valueOf(companyId));
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return codes.stream()
                .filter(nc -> nc != null && !nc.isBlank())
                .distinct()
                .sorted(Comparator.naturalOrder())
                .collect(Collectors.toList());
    }

    private List<CompanySignatureResponseDTO> buildCompanySignatureResponseDTO(List<CompanySignature> companySignatures) {
        if (companySignatures == null || companySignatures.isEmpty()) {
            return List.of();
        }

        return companySignatures.stream()
                .map(this::mapToCompanySignatureResponseDTO)
                .collect(Collectors.toList());
    }

    private CompanySignatureResponseDTO mapToCompanySignatureResponseDTO(CompanySignature signature) {
        return CompanySignatureResponseDTO.builder()
                .companySignatureId(signature.getCompanySignatureId())
                .conditionId(signature.getConditionId())
                .clientId(signature.getCif())
                .nationalCode(signature.getNationalCode())
                .clientName(signature.getClientName())
                .status(signature.getStatus())
                .place(signature.getPlace())
                .signNeedNo(signature.getSignNeedNo())
                .stamp(signature.getStamp())

                .mobile(signature.getMobile())
                .postalcode(signature.getPostalcode())
                .nationalCodeSerial(signature.getNationalCodeSerial())
                .birthDate(signature.getBirthDate())
                .name(signature.getName())
                .family(signature.getFamily())
                .iscomplete(signature.getIscomplete() == 1 ? true : false)
                .build();
    }

    private UserCompleteDTO buildUserCompleteDTO(User user, List<Notification> notifications) {
        UserCompleteDTO.UserCompleteDTOBuilder builder = UserCompleteDTO.builder()
                .userId(user.getUserId())
                .nationalCode(user.getNationalCode())
                .roleId(user.getRoleId())
                .lastLoginDate(user.getLastLoginDate())
                .name(user.getName())
                .family(user.getFamily())
                .companyId(user.getCompanyId())
                .activeMenu(user.getActiveMenu())
                .userIsComplete(user.getIsComplete())
                .needChangePassword(user.getForceChangePassword())

                .notifications(notifications.stream().map(this::mapToNotificationDTO).collect(Collectors.toList()));

        // Load company data if available
        if (user.getCompany() != null) {
            var company = user.getCompany();
            builder.companyName(company.getName())
                    .companyEnName(company.getEnName())
                    .companyNationalId(company.getNationalId())
                    .companyType(company.getCompanyType())
                    .companyTypeId(company.getCompanyType().getDbValue())
                    .bankIsComplete(company.getBankIsComplete())
                    .signatureIsComplete(company.getSignatureIsComplete())
                    .isBankCustomer(user.getCompany().getIsBankCustomer())
                    .bussinessIsComplete(company.getBussinessIsComplete());
        }

        return builder.build();
    }

    private NotificationDTO mapToNotificationDTO(Notification n) {
        return NotificationDTO.builder()
                .notificationId(n.getNotificationId())
                .type(n.getType())
                .message(n.getMessage())
                .title(n.getTitle())
                .isSend(n.getIsSend())
                .isSend(n.getIsSend())
                .expireTime(n.getExpireTime())
                .isEnable(n.getIsEnable())
                .build();
    }

    @Transactional(readOnly = true)
    public List<ProvinceDTO> getAllProvinces() {
        log.info("Fetching all enabled provinces");
        List<Province> provinces = provinceRepository.findAllEnabled();
        return provinces.stream()
                .map(this::mapToProvinceDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CityDTO> getCities() {
        log.info("Fetching cities ");
        List<City> cities = cityRepository.findByEnabled();
        return cities.stream()
                .map(this::mapToCityDTO)
                .collect(Collectors.toList());
    }

    private ProvinceDTO mapToProvinceDTO(Province province) {
        return ProvinceDTO.builder()
                .provinceId(province.getProvinceId())
                .provinceCode(province.getProvinceCode())
                .provinceName(province.getProvinceName())
                .isEnable(province.getIsEnable())
                .build();
    }

    private CityDTO mapToCityDTO(City city) {
        return CityDTO.builder()
                .cityId(city.getCityId())
                .cityName(city.getCityName())
                .isEnable(city.getIsEnable())
                .build();
    }

    @Transactional(readOnly = true)
    public void completeSignatureStep(Long companyId) {
        log.info("Fetching company signatures for companyId: {}", companyId);

        BigDecimal companyIdBigDecimal = BigDecimal.valueOf(companyId);
        Optional<Company> companybyId = companyRepository.findById(companyIdBigDecimal);
        if (!companybyId.isPresent()) {

            throw new BaseException(ERROR_COMPANY_NOT_FOUND_ERROR.getMessage(), ERROR_COMPANY_NOT_FOUND_ERROR.getCode());

        }
        Company company = companybyId.get();

        company.setSignatureIsComplete(BigDecimal.ONE);

        companyRepository.saveAndFlush(company);


    }



}

