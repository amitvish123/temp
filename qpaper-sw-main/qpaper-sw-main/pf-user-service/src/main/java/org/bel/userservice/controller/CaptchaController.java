package org.bel.userservice.controller;
import java.util.Map;
import org.bel.userservice.dto.CaptchaDto;
import org.bel.userservice.dto.CaptchaVerifyDto;
import org.bel.userservice.service.CaptchaRedisService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/captcha")
public class CaptchaController {

    @Autowired
    private CaptchaRedisService CaptchaRedisService;

    @PostMapping("/generate")
    public ResponseEntity<Map<String, String>> generateCaptcha(@RequestBody CaptchaDto captchaDto) {
        Map<String, String> response = CaptchaRedisService.generateCaptcha();
        return ResponseEntity.ok().headers(new HttpHeaders()).contentType(MediaType.APPLICATION_JSON).body(response);
    }

    @PostMapping("/verify")
    public ResponseEntity<Map<String, String>> verifyCaptcha(@RequestBody @Valid CaptchaVerifyDto request) {
        boolean isValid = CaptchaRedisService.verifyCaptcha(request.getCaptchaToken(), request.getCaptchaInput());

        Map<String, String> response = Map.of("success", isValid ? "true" : "false");
        return ResponseEntity.status(isValid ? 200 : 400).body(response);
    }
}
