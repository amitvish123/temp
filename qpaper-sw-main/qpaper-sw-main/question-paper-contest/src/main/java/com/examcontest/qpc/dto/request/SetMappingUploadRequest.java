package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

@Data
public class SetMappingUploadRequest {
    @Valid
    @JsonProperty("requestInfo")
    private RequestInfo requestInfo;
    @NotBlank
    private String examIdentifier;

    @NotBlank
    private String subjectCode;

    @NotEmpty
    private List<SetMappingItem> mappings;

    @Data
    public static class SetMappingItem {
        @NotNull
        private Integer setANo;     // mandatory anchor

        private Integer setBNo;
        private Integer setCNo;
        private Integer setDNo;
    }
}
