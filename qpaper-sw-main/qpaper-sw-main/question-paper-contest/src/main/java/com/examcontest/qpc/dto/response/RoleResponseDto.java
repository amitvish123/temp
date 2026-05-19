package com.examcontest.qpc.dto.response;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@AllArgsConstructor
@NoArgsConstructor
@Data
@Builder
public class RoleResponseDto {
    private String id;
    private String name;
    private String description;
    private String type;
    private String parentRole;
}
