package org.bel.userservice.service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import javax.imageio.ImageIO;

import org.bel.userservice.repository.CaptchaRepo;
import org.springframework.stereotype.Service;

import cn.apiclub.captcha.Captcha;
import cn.apiclub.captcha.backgrounds.GradiatedBackgroundProducer;
import cn.apiclub.captcha.noise.CurvedLineNoiseProducer;
import cn.apiclub.captcha.text.producer.DefaultTextProducer;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import utility.CustomException;

@Service
@Slf4j
public class CaptchaRedisService {

	private final CaptchaRepo captchaRepo;

	public CaptchaRedisService(CaptchaRepo captchaRepo) {
		this.captchaRepo = captchaRepo;
	}

	public Captcha createCaptchaObj(int width, int height) {
		return new Captcha.Builder(width, height).addBackground(new GradiatedBackgroundProducer())
				.addText(new DefaultTextProducer()).addNoise(new CurvedLineNoiseProducer()).build();
	}

	public Map<String, String> generateCaptcha() {
		try {
			log.info("Starting the application for creating captcha");
			Captcha captchaObj = createCaptchaObj(140, 70);
			log.info("CAPTCHA successfully built");
			String captchaText = captchaObj.getAnswer();
			String captchaToken = UUID.randomUUID().toString();
			captchaRepo.storeCaptcha(captchaToken, captchaText);
			log.info("CAPTCHA stored in Redis with token: {}", captchaToken);
			ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
			try {
				ImageIO.write(captchaObj.getImage(), "png", outputStream);
			} catch (IOException e) {
				e.printStackTrace();
			}
			String base64CaptchaImage = Base64.getEncoder().encodeToString(outputStream.toByteArray());
			log.info("CAPTCHA image converted to Base64");
			Map<String, String> response = new HashMap<>();
			response.put("captchaImage", base64CaptchaImage);
			response.put("captchaToken", captchaToken);
			return response;
		} catch (Exception e) {
			log.error("An unexpected error occurred", e);
			throw new CustomException("SERVER_ERROR", "An error occurred while generating CAPTCHA.");
		}
	}

	public boolean verifyCaptcha(@Valid String captchaToken, String captchaInput) {
		String correctCaptchaText = captchaRepo.getCaptcha(captchaToken);

		if (correctCaptchaText != null && correctCaptchaText.equalsIgnoreCase(captchaInput)) {
			captchaRepo.deleteCaptcha(captchaToken);
			return true;
		} else {
			return false;
		}
	}
}
