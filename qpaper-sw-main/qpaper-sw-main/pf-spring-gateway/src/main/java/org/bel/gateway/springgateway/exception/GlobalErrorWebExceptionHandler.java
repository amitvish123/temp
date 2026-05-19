package org.bel.gateway.springgateway.exception;
import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.autoconfigure.web.WebProperties;
import org.springframework.boot.autoconfigure.web.reactive.error.AbstractErrorWebExceptionHandler;
import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.reactive.error.ErrorAttributes;
import org.springframework.context.ApplicationContext;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerCodecConfigurer;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException.InternalServerError;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.server.RequestPredicates;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ResponseStatusException;

import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GlobalErrorWebExceptionHandler extends AbstractErrorWebExceptionHandler {

    public GlobalErrorWebExceptionHandler(
            GlobalErrorAttributes errorAttributes,
            ApplicationContext applicationContext,
            ServerCodecConfigurer serverCodecConfigurer) {
        super(errorAttributes,new WebProperties.Resources(), applicationContext);
        this.setMessageWriters(serverCodecConfigurer.getWriters());
        this.setMessageReaders(serverCodecConfigurer.getReaders());
    }

    @Override
    protected RouterFunction<ServerResponse> getRoutingFunction(ErrorAttributes errorAttributes) {
        return RouterFunctions.route(RequestPredicates.all(), this::renderErrorResponse);
    }

    private Mono<ServerResponse> renderErrorResponse(ServerRequest request) {
        Map<String, Object> errorPropertiesMap = new HashMap<>();
        Throwable throwable = getError(request);
        HttpStatusCode httpStatus = determineHttpStatus(throwable);
        if (throwable instanceof CustomException) {
            CustomException customException = (CustomException) throwable;
            errorPropertiesMap.put("code", customException.getCode());
            errorPropertiesMap.put("message", customException.getMessage());
            errorPropertiesMap.put("errors", customException.getErrors());
        } else if (isDataBufferLimitException(throwable)) {
            errorPropertiesMap.put("code", "FILE_TOO_LARGE");
            errorPropertiesMap.put("message", "File size exceeds the maximum allowed limit.");
        } else {
            errorPropertiesMap.put("code", httpStatus.value());
            errorPropertiesMap.put("message", throwable.getMessage());
        }
        return ServerResponse.status(httpStatus).contentType(MediaType.APPLICATION_JSON_UTF8)
                .body(BodyInserters.fromObject(errorPropertiesMap));
    }

    private boolean isDataBufferLimitException(Throwable throwable) {
        if (throwable instanceof DataBufferLimitException) return true;
        if (throwable.getCause() instanceof DataBufferLimitException) return true;
        return throwable.getMessage() != null && throwable.getMessage().contains("max bytes to buffer");
    }

    private HttpStatusCode determineHttpStatus(Throwable throwable) {
        if (throwable instanceof ResponseStatusException) {
            return ((ResponseStatusException) throwable).getStatusCode();
        } else if (throwable instanceof InternalServerError) {
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
        else if (throwable instanceof RateLimitRequestException) {
            return HttpStatus.TOO_MANY_REQUESTS;
        }
        else if (throwable instanceof HttpClientErrorException) {
            return HttpStatus.BAD_REQUEST;
        }
        else if (throwable instanceof InvalidTokenException) {
            return HttpStatus.BAD_REQUEST;
        }
        else if (throwable instanceof UnAuthorizedException) {
            return HttpStatus.FORBIDDEN;
        }
        else if (isDataBufferLimitException(throwable)) {
            return HttpStatus.PAYLOAD_TOO_LARGE;
        }
        else
            return HttpStatus.INTERNAL_SERVER_ERROR;
    }
}