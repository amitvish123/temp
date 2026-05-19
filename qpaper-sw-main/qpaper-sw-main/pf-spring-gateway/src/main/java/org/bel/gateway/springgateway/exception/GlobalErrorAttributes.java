package org.bel.gateway.springgateway.exception;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.web.error.ErrorAttributeOptions;


import org.springframework.boot.web.reactive.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;



@Component
public class GlobalErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(ServerRequest request, ErrorAttributeOptions options) {
        Map<String, Object> errorMap =  new HashMap<>();
       // Map<String, Object> errorMap = super.getErrorAttributes(request, options);
        // Add additional custom error attributes if needed
        // errorAttributes.put("customAttribute", "customValue");
        Throwable error = getError(request);
        errorMap.put("message", error.getMessage());
        errorMap.put("endpoint url ", request.path());
        return errorMap;
    }
}