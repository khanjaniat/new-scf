package caspco.ir.scf.dto.gam.product;

import lombok.*;
import lombok.extern.jackson.Jacksonized;

import java.util.List;

@Value
@Builder
@Jacksonized
public class GamCreditRequest {
    List<GamCreditData> creditData;
}