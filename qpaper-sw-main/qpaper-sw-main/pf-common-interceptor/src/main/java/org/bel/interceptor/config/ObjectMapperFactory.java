package org.bel.interceptor.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.env.Environment;

import java.util.TimeZone;


public class ObjectMapperFactory {


    private ObjectMapper objectMapper;

    public ObjectMapperFactory( Environment environment) {
        this.objectMapper = new ObjectMapper();
        objectMapper.setTimeZone(TimeZone.getTimeZone("Asia/Kolkata"));
    }

    public ObjectMapper getObjectMapper() {
        return objectMapper;
    }
}
