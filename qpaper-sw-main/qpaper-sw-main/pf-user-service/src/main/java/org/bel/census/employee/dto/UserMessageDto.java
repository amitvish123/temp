package org.bel.census.employee.dto;

import org.bel.census.employee.entity.UserV1;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserMessageDto {

    UserV1 userV1;

    private String message;

    private String messageCode;
}
