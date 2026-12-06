package caspco.ir.scf.service;

import caspco.ir.scf.dto.ScfParamResponseDTO;
import caspco.ir.scf.dto.ScfParamUpdateRequestDTO;
import caspco.ir.scf.dto.WorkflowStepScfParamResponseDTO;
import caspco.ir.scf.dto.WorkflowStepScfParamUpsertRequestDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.ScfParam;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.CreditTypeRepository;
import caspco.ir.scf.repository.ScfParamRepository;
import caspco.ir.scf.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminScfParamService {

    private final ScfParamRepository scfParamRepository;
    private final ScfParamService scfParamService;
    private final WorkflowStepRepository workflowStepRepository;
    private final CreditTypeRepository creditTypeRepository;

    @Transactional(readOnly = true)
    public List<ScfParamResponseDTO> getParamsExcludingWorkflowSteps() {
        return scfParamRepository.findAllExcludingWorkflowStepCodes().stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<WorkflowStepScfParamResponseDTO> getWorkflowStepParamsByCreditType(BigDecimal creditTypeId) {
        creditTypeRepository.findById(creditTypeId)
                .orElseThrow(() -> new BaseException("نوع اعتبار یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getWorkflowStepParamsByCreditType creditTypeId=%s", creditTypeId)));

        List<WorkflowStep> steps = workflowStepRepository.findAllByCreditTypeIdAndActorTypeInOrderByStepOrderAsc(
                creditTypeId, List.of("BUYER", "SELLER"));
        if (steps.isEmpty()) {
            return List.of();
        }

        List<String> stepCodes = steps.stream()
                .map(WorkflowStep::getStepCode)
                .filter(code -> code != null && !code.isBlank())
                .collect(Collectors.toList());

        Map<String, ScfParam> paramsByName = scfParamRepository.findByNameIn(stepCodes).stream()
                .collect(Collectors.toMap(ScfParam::getName, Function.identity(), (a, b) -> a));

        return steps.stream()
                .map(step -> toWorkflowStepParamDTO(step, paramsByName.get(step.getStepCode())))
                .collect(Collectors.toList());
    }

    @Transactional
    public WorkflowStepScfParamResponseDTO upsertWorkflowStepParam(WorkflowStepScfParamUpsertRequestDTO request) {
        WorkflowStep step = workflowStepRepository.findById(request.getWorkflowStepId())
                .orElseThrow(() -> new BaseException("مرحله گردش کار یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("upsertWorkflowStepParam workflowStepId=%s", request.getWorkflowStepId())));

        if (step.getStepCode() == null || step.getStepCode().isBlank()) {
            throw new BaseException("کد مرحله گردش کار نامعتبر است", ErrorCode.INVALID_REQUEST.getCode(),
                    fmt("upsertWorkflowStepParam workflowStepId=%s stepCode blank", request.getWorkflowStepId()));
        }

        ScfParam param = scfParamRepository.findByName(step.getStepCode()).orElse(null);
        if (param == null) {
            param = ScfParam.builder()
                    .name(step.getStepCode())
                    .build();
        }

        param.setValue(request.getValue().trim());
        param.setIsEnable(request.getIsEnable());
        param.setDescription(request.getDescription().trim());

        ScfParam saved = scfParamRepository.save(param);
        scfParamService.reloadEnabledParams();
        log.info("Workflow-step ScfParam upserted - scfParamId: {}, stepCode: {}, isEnable: {}",
                saved.getId(), saved.getName(), saved.getIsEnable());
        return toWorkflowStepParamDTO(step, saved);
    }

    @Transactional
    public ScfParamResponseDTO updateParam(ScfParamUpdateRequestDTO request) {
        ScfParam param = scfParamRepository.findById(request.getId())
                .orElseThrow(() -> new BaseException("پارامتر یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("updateParam scfParamId=%s", request.getId())));

        param.setValue(request.getValue() != null ? request.getValue().trim() : null);
        param.setIsEnable(request.getIsEnable());
        param.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        ScfParam saved = scfParamRepository.save(param);
        scfParamService.reloadEnabledParams();
        log.info("ScfParam updated - scfParamId: {}, isEnable: {}", saved.getId(), saved.getIsEnable());
        return toResponseDTO(saved);
    }

    private ScfParamResponseDTO toResponseDTO(ScfParam param) {
        return ScfParamResponseDTO.builder()
                .id(param.getId())
                .name(param.getName())
                .value(param.getValue())
                .isEnable(param.getIsEnable())
                .description(param.getDescription())
                .build();
    }

    private WorkflowStepScfParamResponseDTO toWorkflowStepParamDTO(WorkflowStep step, ScfParam param) {
        WorkflowStepScfParamResponseDTO.WorkflowStepScfParamResponseDTOBuilder builder =
                WorkflowStepScfParamResponseDTO.builder()
                        .workflowStepId(step.getWorkflowStepId())
                        .stepCode(step.getStepCode())
                        .stepName(step.getStepName())
                        .stepNameForUser(step.getStepNameForUser())
                        .creditTypeId(step.getCreditTypeId())
                        .stepOrder(step.getStepOrder());

        if (param != null) {
            builder.id(param.getId())
                    .value(param.getValue())
                    .isEnable(param.getIsEnable())
                    .description(param.getDescription());
        }
        return builder.build();
    }
}
