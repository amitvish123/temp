package com.examcontest.qpc.service;

import com.examcontest.qpc.dto.gatewayDto.AuthResponseDto;
import com.examcontest.qpc.dto.gatewayDto.RequestInfo;
import com.examcontest.qpc.dto.gatewayDto.User;
import com.examcontest.qpc.dto.gatewayDto.ValidateTokenReq;
import com.examcontest.qpc.dto.request.UserSearchDto;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthClientService {

    @Value("${pf.userservice.host}")
    private String userHost;

    @Value("${pf.userservice.ctx}")
    private String userCtx;

    @Value("${pf.userservice.validateToken}")
    private String validateTokenPath;

    @Value("${pf.userservice.search}")
    private String userSearch;

    private final RestTemplate restTemplate = new RestTemplate();

    public AuthResponseDto validateToken(String token) {

        if (token == null || token.isBlank()) {
            throw new RuntimeException("Authorization token is missing");
        }

        // Removing the Bearer prefix
        String authToken = token.startsWith("Bearer ")
                ? token.substring(7)
                : token;

        // Prepare request Body
        ValidateTokenReq validateReq = new ValidateTokenReq();
        RequestInfo requestInfo = new RequestInfo();
        requestInfo.setAuthToken(authToken);
        validateReq.setRequestInfo(requestInfo);

        String url = userHost + userCtx + validateTokenPath;

        ResponseEntity<AuthResponseDto> response =
                restTemplate.postForEntity(
                        url,
                        validateReq,
                        AuthResponseDto.class
                );

        return response.getBody();
    }
    public List<User> searchUsers(UserSearchDto request) {

        String url = userHost + userCtx  + userSearch;

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        RestTemplate restTemplate = new RestTemplate();
        HttpEntity<UserSearchDto> entity = new HttpEntity<>(request, headers);
        ResponseEntity<List<User>> response =
                restTemplate.exchange(
                        url,
                        HttpMethod.POST,
                        entity,
                        new ParameterizedTypeReference<List<User>>() {}
                );
        return response.getBody();
    }
}
