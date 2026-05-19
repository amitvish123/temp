package com.examcontest.qpc.dto.response;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeResponseDto {
    private int totalUsersSentForCreation;
    private int totalUsersNotCreated;
    private int totalUsersCreated;
    private List<UserDto> usersCreated;
    private List<UserDto> usersCreationFailed;
    private int totalExistingUsers;
    private List<UserDto> existingUserDetails;
    private String finalMessage;
}