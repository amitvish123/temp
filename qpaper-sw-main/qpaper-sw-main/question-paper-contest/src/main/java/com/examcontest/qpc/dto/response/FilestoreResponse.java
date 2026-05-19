package com.examcontest.qpc.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

@Getter
@Setter
@ToString
@AllArgsConstructor
public class FilestoreResponse {

    private String user_uuid;
    private String tenant_id;
    private String filename;
    private String filestore_id;
    private String module_id;
}
