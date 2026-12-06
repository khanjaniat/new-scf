package caspco.ir.scf.service;

import caspco.ir.scf.dto.BranchAddWorkflowConfigRequestDTO;
import caspco.ir.scf.dto.CreditType;
import caspco.ir.scf.dto.WorkflowConfigRequestDTO;
import caspco.ir.scf.dto.WorkflowConfigResponseDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;

import static caspco.ir.scf.exception.ExceptionLog.fmt;
import caspco.ir.scf.model.ProviderBranch;
import caspco.ir.scf.model.WorkflowConfig;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.CreditTypeRepository;
import caspco.ir.scf.repository.ProviderBranchRepository;
import caspco.ir.scf.repository.WorkflowConfigRepository;
import caspco.ir.scf.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ErrorCode.BRANCH_NOT_ACTIVE_ERROR;
import static caspco.ir.scf.exception.ErrorCode.INVALID_REQUEST;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkflowConfigService {

    private static final String[] BANK_CHECK_STEP_CODES_CREDIT_TYPE_1 =
            {"BANK_CHECK_1", "BANK_CHECK_2", "BANK_CHECK_3"};
    private static final String[] BANK_CHECK_STEP_CODES_CREDIT_TYPE_5 =
            {"BANK_CHECK_21", "BANK_CHECK_22", "BANK_CHECK_23"};
    private static final String[] BANK_CHECK_STEP_CODES_CREDIT_TYPE_4 =
            {"BANK_CHECK_63", "BANK_CHECK_64", "BANK_CHECK_65"};

    private final WorkflowConfigRepository workflowConfigRepository;
    private final ProviderBranchRepository providerBranchRepository;
    private final WorkflowStepRepository workflowStepRepository;
    private final CreditTypeRepository creditTypeRepository;


    @Transactional
    public WorkflowConfigResponseDTO createWorkflowConfig(BranchAddWorkflowConfigRequestDTO request) {

        WorkflowConfig saved;
        log.info("Creating WorkflowConfig for providerBranchId: {}, bankApprovalSteps: {}",
                request.getProviderBranchId(), request.getProviderBranchId());

        ProviderBranch providerBranch = providerBranchRepository.findById(request.getProviderBranchId())
                .orElseThrow(() -> new BaseException("شعبه یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("createWorkflowConfig providerBranchId=%s", request.getProviderBranchId())));

        if (providerBranch.getStatus().intValue() != 1) {
            throw new BaseException(BRANCH_NOT_ACTIVE_ERROR.getMessage(), BRANCH_NOT_ACTIVE_ERROR.getCode(),
                    fmt("createWorkflowConfig providerBranchId=%s branchStatus=%s", request.getProviderBranchId(), providerBranch.getStatus()));
        }


        Optional<WorkflowConfig> byProviderBranchIdAndCreditTypeId = workflowConfigRepository.findByProviderBranchIdAndCreditTypeId(
                request.getProviderBranchId(), BigDecimal.valueOf(request.getCreditTypeId())
        );

        WorkflowConfigRequestDTO buildRequest = WorkflowConfigRequestDTO.builder()
                .creditTypeId(CreditType.fromDbValue(request.getCreditTypeId()))
                .providerBranchId(request.getProviderBranchId())
                .step1StepId(request.isStep1StepId())
                .step2StepId(request.isStep2StepId())
                .step3StepId(request.isStep3StepId())
                .build();

        if (byProviderBranchIdAndCreditTypeId.isPresent()) {

            WorkflowConfig existing = byProviderBranchIdAndCreditTypeId.get();


            buildWorkflowConfig(buildRequest, existing);
            saved = workflowConfigRepository.save(existing);
        } else {
            WorkflowConfig config = buildWorkflowConfig(buildRequest, null);
            saved = workflowConfigRepository.save(config);
        }


        log.info("WorkflowConfig created with id: {}", saved.getWorkflowConfigId());
        return toResponseDTO(saved);
    }


    @Transactional(readOnly = true)
    public List<WorkflowConfigResponseDTO> getWorkflowConfigsByBranch(BigDecimal providerBranchId) {
        log.info("Getting WorkflowConfigs for providerBranchId: {}", providerBranchId);

        providerBranchRepository.findById(providerBranchId)
                .orElseThrow(() -> new BaseException("شعبه یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getWorkflowConfigsByBranch providerBranchId=%s", providerBranchId)));

        return workflowConfigRepository.findByProviderBranchIdOrderByCreditTypeIdAsc(providerBranchId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }


    private WorkflowConfig buildWorkflowConfig(WorkflowConfigRequestDTO request, WorkflowConfig existing) {
        WorkflowConfig config = existing != null ? existing : new WorkflowConfig();

        int steps = 0;
        BigDecimal creditTypeId = BigDecimal.valueOf(request.getCreditTypeId().getDbValue());
        String[] bankCheckStepCodes = getBankCheckStepCodes(request.getCreditTypeId());

        config.setProviderBranchId(request.getProviderBranchId());
        config.setCreditTypeId(creditTypeId);

        if (request.isStep1StepId()) {
            steps++;
            config.setStep1StepId(resolveBankCheckStepId(creditTypeId, bankCheckStepCodes[0]));
        } else {
            throw new BaseException("شعبه باید حداقل یک مرحله تایید باید داشته باشد", ErrorCode.VALIDATION_FAILED.getCode(),
                    fmt("buildWorkflowConfig providerBranchId=%s step1=false", request.getProviderBranchId()));
        }
        if (request.isStep2StepId()) {
            steps++;
            config.setStep2StepId(resolveBankCheckStepId(creditTypeId, bankCheckStepCodes[1]));
        } else {
            config.setStep2StepId(null);
        }
        if (request.isStep3StepId()) {
            steps++;
            config.setStep3StepId(resolveBankCheckStepId(creditTypeId, bankCheckStepCodes[2]));
        } else {
            config.setStep3StepId(null);
        }

        config.setBankApprovalSteps(BigDecimal.valueOf(steps));
        config.setIsActive(BigDecimal.ONE);

        return config;
    }

    private String[] getBankCheckStepCodes(CreditType creditType) {
        if (creditType == CreditType.BRATDISCOUNT) {
            return BANK_CHECK_STEP_CODES_CREDIT_TYPE_5;
        }else if(creditType == CreditType.BRATTRANSAFER){
            return BANK_CHECK_STEP_CODES_CREDIT_TYPE_4;
        }
        return BANK_CHECK_STEP_CODES_CREDIT_TYPE_1;
    }

    private BigDecimal resolveBankCheckStepId(BigDecimal creditTypeId, String stepCode) {
        return workflowStepRepository.findByStepCodeAndCreditType(stepCode, creditTypeId)
                .map(WorkflowStep::getWorkflowStepId)
                .orElseThrow(() -> new BaseException(
                        String.format("مرحله گردش یافت نشد: %s", stepCode),
                        INVALID_REQUEST.getCode(),
                        fmt("buildWorkflowConfig creditTypeId=%s stepCode=%s", creditTypeId, stepCode)));
    }

    private WorkflowConfigResponseDTO toResponseDTO(WorkflowConfig config) {
        String branchCode = null, branchName = null;
        ProviderBranch branch = config.getProviderBranchId() != null
                ? providerBranchRepository.findById(config.getProviderBranchId()).orElse(null)
                : null;
        if (branch != null) {
            branchCode = branch.getBranchCode();
            branchName = branch.getBranchName();
        }

        String creditTypeName = config.getCreditTypeId() != null
                ? creditTypeRepository.findById(config.getCreditTypeId())
                        .map(caspco.ir.scf.model.CreditType::getName).orElse(null)
                : null;

        String step1Code = config.getStep1StepId() != null
                ? workflowStepRepository.findById(config.getStep1StepId()).map(ws -> ws.getStepCode()).orElse(null)
                : null;
        String step2Code = config.getStep2StepId() != null
                ? workflowStepRepository.findById(config.getStep2StepId()).map(ws -> ws.getStepCode()).orElse(null)
                : null;
        String step3Code = config.getStep3StepId() != null
                ? workflowStepRepository.findById(config.getStep3StepId()).map(ws -> ws.getStepCode()).orElse(null)
                : null;

        return WorkflowConfigResponseDTO.builder()
                .workflowConfigId(config.getWorkflowConfigId())
                .providerBranchId(config.getProviderBranchId())
                .providerBranchCode(branchCode)
                .providerBranchName(branchName)
                .creditTypeId(config.getCreditTypeId())
                .creditTypeName(creditTypeName)
                .bankApprovalSteps(config.getBankApprovalSteps())
                .step1(config.getStep1StepId() == null ? false : true)
                .step2(config.getStep2StepId() == null ? false : true)
                .step3(config.getStep3StepId() == null ? false : true)
                .isActive(config.getIsActive())
                .build();
    }
}
