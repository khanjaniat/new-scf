package caspco.ir.scf.dto.gam;

import lombok.Builder;
import lombok.Value;
import lombok.extern.jackson.Jacksonized;

@Value
@Builder
@Jacksonized
public class GamBaseResponse<T> {

    Integer errorCode;
    String errorDescription;
    T data;
}
