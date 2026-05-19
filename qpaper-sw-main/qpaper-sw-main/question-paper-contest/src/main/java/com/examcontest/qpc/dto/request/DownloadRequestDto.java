package com.examcontest.qpc.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class DownloadRequestDto {
    @NotBlank(message = "File Id is required.")
    private String fileStoreId;
    private String masterQnCode;
    private String examIdentifier;
}
