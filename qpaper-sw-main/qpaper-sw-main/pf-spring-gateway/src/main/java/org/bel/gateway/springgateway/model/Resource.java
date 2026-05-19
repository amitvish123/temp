package org.bel.gateway.springgateway.model;

import lombok.Data;

@Data
public class Resource {

	private String id;
	private String name;
	private String displayName;
	private String type;
	private String path;
	private String orderNo;
	private String icon;
	private boolean enabled;

	private String link;
	
	private String apiEndpoint;


}
