package com.examcontest.qpc.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class EncryptedEnvelope {
    private String scheme;
    @JsonProperty("wrapped_key")
    private String wrappedKey;
    private String nonce;
    private String ciphertext;
}
