package org.bel.gateway.springgateway;

import java.lang.reflect.Type;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import lombok.extern.slf4j.Slf4j;
import org.bel.gateway.springgateway.model.ResourceAccess;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;
import org.springframework.retry.support.RetryTemplate;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import jakarta.annotation.PostConstruct;

@Component
@Slf4j
public class RoleAccessLoader {

	@Value("${pf.mdms.host}")
	private String mdmsServiceHost;

	@Value("${pf.mdms.uri}")
	private String mdmsServiceUri;

	@Autowired
    private RetryTemplate retryTemplate;
	
	@Autowired
	private RestTemplate restTemplate;

	private static Map<String, Set<String>> uriRolesMap;

	@PostConstruct
	public void init() {
		try {
			retryTemplate.execute(context -> {
				fetchAllResources();
				return null;
			});
		} catch (Exception e) {
			log.error("Failed to load resource access data from MDMS after multiple attempts. ", e.getMessage());
		}
	}

	public void fetchAllResources(){
		HttpHeaders headers = new HttpHeaders();
		headers.setContentType(MediaType.APPLICATION_JSON);
		String requestObj = """
				{
				  "requestInfo": {}
				}
				""";

		HttpEntity<String> requestEntity = new HttpEntity<>(requestObj, headers);
		try {
		ResponseEntity<String> response = restTemplate.postForEntity(mdmsServiceHost + mdmsServiceUri, requestEntity,
				String.class);
		if (response.getStatusCode() != HttpStatus.OK) {
			throw new RuntimeException("Problem Accessing Resource Access");
		}
		Type listType = new TypeToken<List<ResourceAccess>>() {
		}.getType();
		List<ResourceAccess> resourceAccessList = new Gson().fromJson(response.getBody(), listType);
		uriRolesMap = groupByResourceUri(resourceAccessList);
		log.info("Successfully loaded resourceAccessList. No of resources-access entries loaded: " + resourceAccessList.size());
		}
		catch (Exception e) {
			log.error(e.getLocalizedMessage());
			throw e;
		}
	}

	private static Map<String, Set<String>> groupByResourceUri(List<ResourceAccess> accessList) {
		return accessList.stream().filter(access -> access.getResource().getApiEndpoint() != null) .collect(Collectors.groupingBy(access -> access.getResource().getApiEndpoint(),
				Collectors.mapping(access -> access.getRole().getId(), Collectors.toSet())));
	}

	public static Map<String, Set<String>> getUriRolesMap() {
		return uriRolesMap;
	}

	public static void setUriRolesMap(Map<String, Set<String>> uriRolesMap) {
		RoleAccessLoader.uriRolesMap = uriRolesMap;
	}



}
