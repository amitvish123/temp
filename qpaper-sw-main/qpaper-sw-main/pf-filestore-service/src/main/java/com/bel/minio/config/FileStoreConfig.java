package com.bel.minio.config;

import java.util.List;
import java.util.Map;
import java.util.Set;


import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import jakarta.annotation.PostConstruct;
import lombok.Getter;

@Configuration
@Getter
public class FileStoreConfig {

	@Value("${belfs.image.charset.type}")
	private String imageCharsetType;
	
	@Value("#{${belfs.allowed.formats.map}}")
	private Map<String,List<String>> allowedFormatsMap;
	
	private Set<String> allowedKeySet;
	
	@Value("${belfs.filesize.max}")
	private long maxFileSize;
	
	@PostConstruct
	private void enrichKeysetForFormats() {
		allowedKeySet = allowedFormatsMap.keySet();
	}
}
