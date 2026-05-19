package org.bel.userservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

import org.bel.userservice.entity.User;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BulkUsersResponseDto {
    private Integer totalUsersSentForCreation;
    private Integer totalUsersCreated;
    private Integer totalUsersNotCreated;
    private List<User> usersCreated;
    private List<String> errorDescList;
}