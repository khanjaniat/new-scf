package caspco.ir.scf.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InvoiceSystemSummaryDTO {

    private List<FinancialRequestStatusCreditTypeCountDTO> financialRequestsByStatusAndCreditType;


//    private List<FinancialRequestStatusCountDTO> financialRequestsByStatus;


//    private List<FinancialRequestWorkflowStepCountDTO> openFinancialRequestsByWorkflowStep;


    private List<CreditAccountsStatusCreditTypeCountDTO> creditAccountsByStatusAndCreditType;

    private List<CreditRequestNotCompleteCreditTypeCountDTO> creditAccountsNotCompleteByStatusAndCreditType;


    private Long registeredCompaniesCount;
}
