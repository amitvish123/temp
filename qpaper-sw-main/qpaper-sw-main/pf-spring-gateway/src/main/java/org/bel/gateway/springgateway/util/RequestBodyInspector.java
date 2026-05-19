package org.bel.gateway.springgateway.util;

import java.util.HashMap;


public class RequestBodyInspector {
    private HashMap<String, Object> requestBody;

    public RequestBodyInspector(HashMap<String, Object> requestBody) {
        this.requestBody = requestBody;
    }

    public boolean isRequestInfoPresent() {
        return requestBody != null && isRequestInfoContainerFieldPresent();
    }

    public HashMap<String, Object> getRequestBody() {
        return requestBody;
    }

    public void updateRequestInfo(HashMap<String, Object> requestInfo) {
        if (!isRequestInfoPresent()) {
            return;
        }
        requestBody.put(getRequestInfoFieldNamePresent(), requestInfo);
    }

    @SuppressWarnings("unchecked")
    public HashMap<String, Object> getRequestInfo() {
        if (isRequestInfoPresent()) {
            return (HashMap<String, Object>) requestBody.get(getRequestInfoFieldNamePresent());
        }
        return null;
    }

    private String getRequestInfoFieldNamePresent() {
        if (isPascalCasePresent()) {
            return "RequestInfo";
        } else {
            return "requestInfo";
        }
    }

    private boolean isRequestInfoContainerFieldPresent() {
        return isPascalCasePresent() || isCamelCasePresent();
    }

    private boolean isCamelCasePresent() {
        return requestBody.containsKey("requestInfo");
    }

    private boolean isPascalCasePresent() {
        return requestBody.containsKey("RequestInfo");
    }

}
