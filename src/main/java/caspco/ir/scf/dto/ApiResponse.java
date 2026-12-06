package caspco.ir.scf.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse {

    private Integer httpcode;
    

    private String body;
    

    public boolean isSuccess() {
        return httpcode != null && httpcode >= 200 && httpcode < 300;
    }
    

    public boolean isClientError() {
        return httpcode != null && httpcode >= 400 && httpcode < 500;
    }
    

    public boolean isServerError() {
        return httpcode != null && httpcode >= 500 && httpcode < 600;
    }
}

