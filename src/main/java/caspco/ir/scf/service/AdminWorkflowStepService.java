package caspco.ir.scf.service;

import caspco.ir.scf.dto.WorkflowStepResponseDTO;
import caspco.ir.scf.dto.WorkflowStepUpdateRequestDTO;
import caspco.ir.scf.exception.BaseException;
import caspco.ir.scf.exception.ErrorCode;
import caspco.ir.scf.model.WorkflowStep;
import caspco.ir.scf.repository.CreditTypeRepository;
import caspco.ir.scf.repository.WorkflowStepRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import static caspco.ir.scf.exception.ExceptionLog.fmt;

@Service
@RequiredArgsConstructor
@Slf4j
public class AdminWorkflowStepService {

    private final WorkflowStepRepository workflowStepRepository;
    private final CreditTypeRepository creditTypeRepository;

    @Transactional(readOnly = true)
    public List<WorkflowStepResponseDTO> getWorkflowStepsByCreditTypeId(BigDecimal creditTypeId) {
        creditTypeRepository.findById(creditTypeId)
                .orElseThrow(() -> new BaseException("نوع اعتبار یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("getWorkflowStepsByCreditTypeId creditTypeId=%s", creditTypeId)));

        return workflowStepRepository.findAllByCreditTypeIdOrderByStepOrderAsc(creditTypeId).stream()
                .map(this::toResponseDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public List<WorkflowStepResponseDTO> updateWorkflowSteps(List<WorkflowStepUpdateRequestDTO> requests) {
        return requests.stream()
                .map(this::updateWorkflowStep)
                .collect(Collectors.toList());
    }

    private WorkflowStepResponseDTO updateWorkflowStep(WorkflowStepUpdateRequestDTO request) {
        WorkflowStep step = workflowStepRepository.findById(request.getWorkflowStepId())
                .orElseThrow(() -> new BaseException("مرحله گردش کار یافت نشد", ErrorCode.USER_NOT_FOUND.getCode(),
                        fmt("updateWorkflowStep workflowStepId=%s", request.getWorkflowStepId())));


        step.setStepNameForUser(request.getStepNameForUser() != null ? request.getStepNameForUser().trim() : null);

        boolean confirmRequired = Boolean.TRUE.equals(request.getIsConfirmComments());
        if (confirmRequired) {
            step.setIsConfirmComments(1);
            step.setConfirmComments(
                    request.getConfirmComments() != null && !request.getConfirmComments().isBlank()
                            ? request.getConfirmComments().trim()
                            : null);
        } else {
//            if (request.getConfirmComments() != null && !request.getConfirmComments().isBlank()) {
//                throw new BaseException(
//                        "در صورت غیرفعال بودن نیاز به توضیحات تایید، امکان ثبت توضیحات وجود ندارد",
//                        ErrorCode.VALIDATION_FAILED.getCode(),
//                        fmt("updateWorkflowStep workflowStepId=%s isConfirmComments=false confirmCommentsProvided=true",
//                                request.getWorkflowStepId()));
//            }
            step.setIsConfirmComments(0);
            step.setConfirmComments(null);
        }

        WorkflowStep saved = workflowStepRepository.save(step);
        log.info("WorkflowStep updated - workflowStepId: {}, isConfirmComments: {}",
                saved.getWorkflowStepId(), saved.getIsConfirmComments());
        return toResponseDTO(saved);
    }

    private WorkflowStepResponseDTO toResponseDTO(WorkflowStep step) {
        return WorkflowStepResponseDTO.builder()
                .workflowStepId(step.getWorkflowStepId())
                .stepCode(step.getStepCode())
                .stepName(step.getStepName())
                .stepNameForUser(step.getStepNameForUser())
                .confirmComments(step.getConfirmComments())
                .stepOrder(step.getStepOrder())
                .actorType(step.getActorType())
                .creditTypeId(step.getCreditTypeId())
                .allowedRoles(step.getAllowedRoles())
                .allowedActions(step.getAllowedActions())
                .isConfirmComments(step.getIsConfirmComments() == 1 ? true : false)
                .build();
    }
}
