package org.bel.mdms.dto;

import org.bel.mdms.entity.User;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class UserMessageDto {

    User user;

    private String message;

    private String messageCode;
}
