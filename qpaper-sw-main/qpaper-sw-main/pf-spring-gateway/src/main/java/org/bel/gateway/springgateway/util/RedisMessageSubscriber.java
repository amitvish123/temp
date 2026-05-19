package org.bel.gateway.springgateway.util;

import jakarta.annotation.PostConstruct;
import org.bel.gateway.springgateway.RoleAccessLoader;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.restart.RestartEndpoint;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import reactor.util.retry.Retry;

import java.time.Duration;

@Service
@Slf4j
public class RedisMessageSubscriber{

    @Value("${channel}")
    private String channel;

    @Autowired
    private ReactiveRedisTemplate<String,Object> reactiveRedisTemplate;

    @Autowired
    private RoleAccessLoader roleAccessLoader;

    @PostConstruct
    public void init(){

        reactiveRedisTemplate.listenToChannel(channel).doOnNext(message -> {
            if(message.getMessage().equals("RESOURCE_UPDATED")){
                try {

                    roleAccessLoader.fetchAllResources();

                } catch (Exception e) {

                    e.printStackTrace();
                    log.error("Failed to reload the resources: ", e);

                }
            }
        }).doOnError(error -> {
            log.error("Error occurred while listening to Redis channel: ", error);
        }).retryWhen(Retry.backoff(10, Duration.ofSeconds(10))).subscribe();

    }
}
