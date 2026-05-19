package org.bel.userservice.repository;

import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.extern.slf4j.Slf4j;
import utility.CustomException;

@Service
@Slf4j
public class CaptchaRepo {

	@Value("${captcha.expiration}")
	private  long CAPTCHA_EXPIRATION;
	@Value("${captcha.key-prefix}")
	private String captchaKeyPrefix;
	
//	private static final long CAPTCHA_EXPIRATION = captchaExpiration;

	@Autowired
	private StringRedisTemplate redisTemplate;

	// Store CAPTCHA in Redis with expiration time
	public void storeCaptcha(String captchaToken, String captchaText) {
		try {
			String keyWithPrefix = captchaKeyPrefix + captchaToken; // Use the prefix from application.properties
			redisTemplate.opsForValue().set(keyWithPrefix, captchaText, CAPTCHA_EXPIRATION, TimeUnit.MINUTES);
		} catch (Exception e) {
			log.error("Error storing CAPTCHA token: {}", captchaToken, e);
			throw new CustomException("STORE_CAPTCHA_ERROR", e.getMessage());
		}
	}

	// Retrieve CAPTCHA from Redis
	public String getCaptcha(String captchaToken) {
		try {
			String keyWithPrefix = captchaKeyPrefix + captchaToken;
			String storedCaptcha = redisTemplate.opsForValue().get(keyWithPrefix);
			if (storedCaptcha == null) {
				throw new CustomException("INVALID_TOKEN", "Captcha is expired. Please refresh the captcha image");
			}
			return storedCaptcha;
		} catch (CustomException e) {
			throw new CustomException("GET_CAPTCHA_ERROR", e.getMessage());
		}
	}

	public void deleteCaptcha(String captchaToken) {
		try {
			String keyWithPrefix = captchaKeyPrefix + captchaToken;
			redisTemplate.delete(keyWithPrefix);
		} catch (Exception e) {
			log.error("Error deleting CAPTCHA token: {}", captchaToken, e);
			throw new CustomException("DELETE_CAPTCHA_ERROR", e.getMessage());
		}
	}
}
