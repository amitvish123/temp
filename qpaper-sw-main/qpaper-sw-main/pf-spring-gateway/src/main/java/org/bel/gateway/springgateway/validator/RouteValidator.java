package org.bel.gateway.springgateway.validator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;

import java.util.*;

@Component
public class RouteValidator {

	@Value("${openendpoints}")
	private List<String> openapiEndpoints;

	@Value("${mixedendpoints}")
	private List<String> mixedEndpoints;

	@Value("${candidateendpoints}")
	private List<String> candidateEndpoints;

	public boolean shouldApplyFilters(ServerHttpRequest request) {
	    String path = request.getURI().getPath();
	    return mixedEndpoints.stream().noneMatch(path::contains)
	        && openapiEndpoints.stream().noneMatch(path::contains)
	        && candidateEndpoints.stream().noneMatch(path::contains);
	}

	public boolean shouldOnlyAuthenticate(ServerHttpRequest request) {
	    String path = request.getURI().getPath();
	    return mixedEndpoints.stream().anyMatch(path::contains);
	}

	public boolean isCandidateEndpoint(ServerHttpRequest request) {
	    String path = request.getURI().getPath();
	    return candidateEndpoints.stream().anyMatch(path::contains);
	}
	

}