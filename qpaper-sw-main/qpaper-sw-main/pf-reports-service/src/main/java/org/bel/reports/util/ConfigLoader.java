package org.bel.reports.util;
 
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Map;

@Component
@Slf4j
public class ConfigLoader {

	@Value("${data.json.filePath.screenConfig}")
	private String screenConfigPath;

	@Value("${data.json.filePath.chartApiConfig}")
	private String chartApiConfigPath;

	@Autowired
	private ObjectMapper objectMapper;

	private Map<String, Object> screenConfig;
	private Map<String, Object> chartApiConfig;

	@PostConstruct
	public void loadConfigurations() {
		loadScreenConfig();
		loadChartApiConfig();
	}

	private void loadScreenConfig() {
		try {
			ClassPathResource resource = new ClassPathResource(screenConfigPath);
			byte[] jsonData = resource.getInputStream().readAllBytes();
			screenConfig = objectMapper.readValue(jsonData, Map.class);
			log.info("ScreenConfig loaded successfully!");
		} catch (IOException e) {
			throw new RuntimeException("Failed to load ScreenConfig.json", e);
		}
	}

	private void loadChartApiConfig() {
		String filePath = chartApiConfigPath; // Path to your ChartApiConfig.json
		try {
			ClassPathResource resource = new ClassPathResource(chartApiConfigPath);
			byte[] jsonData = resource.getInputStream().readAllBytes();
			chartApiConfig = objectMapper.readValue(jsonData, Map.class);
			log.info("ChartApiConfig loaded successfully!");
		} catch (IOException e) {
			throw new RuntimeException("Failed to load ChartApiConfig.json", e);
		}
	}

	public Map<String, Object> getScreenConfig() {
		return screenConfig;
	}

	public Map<String, Object> getChartApiConfig() {
		return chartApiConfig;
	}
}
