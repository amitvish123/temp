package com.examcontest.qpc.dto.request;

import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import lombok.Data;

@Data
public class QuestionFileUploadRequest {
    private RequestInfo requestInfo;      // assuming you already have this class
    private String masterQnCode;
    private String englishFileStoreId;    // optional
    private String hindiFileStoreId;      // optional
    private boolean clearEnglishFile;     // true = explicitly clear english file to null
    private boolean clearHindiFile;       // true = explicitly clear hindi file to null
}
