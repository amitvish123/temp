package org.bel.mdms.dto;

import lombok.Data;

@Data
public class RequestWrapper {
    private RequestInfo requestInfo;
    private String name;
    private String code;
}