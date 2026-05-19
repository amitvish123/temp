package org.bel.gateway.springgateway.util;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.ReactiveRedisConnectionFactory;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.ReactiveRedisTemplate;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.serializer.GenericToStringSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

@Configuration
public class RedisConfig {

    @Value("${redis.mode:redis}")
    private String redisMode;

    @Value("${spring.data.redis.host:localhost}")
    private String host;

    @Value("${spring.data.redis.port:6379}")
    private int port;

    @Value("${spring.redis.sentinel.master}")
    private String master;

    @Value("${spring.redis.sentinel.nodes}")
    private String nodes;

    @Value("${spring.redis.password:}") // Default to empty if no password
    private String password;

    @Bean
    public LettuceConnectionFactory redisConnectionFactory() {
        if ("sentinel".equalsIgnoreCase(redisMode)) {
            // Parse the sentinel nodes from the properties
            List<String> sentinelNodes = Arrays.stream(nodes.split(","))
                    .collect(Collectors.toList());

            RedisSentinelConfiguration sentinelConfig = new RedisSentinelConfiguration()
                    .master(master);

            sentinelNodes.forEach(node -> {
                String[] parts = node.split(":");
                sentinelConfig.sentinel(parts[0], Integer.parseInt(parts[1]));
            });

            // Set password if provided
            if (!password.isEmpty()) {
                sentinelConfig.setPassword(password);
            }

            return new LettuceConnectionFactory(sentinelConfig);}
        else {
            RedisStandaloneConfiguration standaloneConfig = new RedisStandaloneConfiguration(host, port);
            if (!password.isEmpty()) {
                standaloneConfig.setPassword(password);
            }
            return new LettuceConnectionFactory(standaloneConfig);
        }
    }

	@Bean
    public StringRedisTemplate stringRedisTemplate(LettuceConnectionFactory connectionFactory) {
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.setValueSerializer(new GenericToStringSerializer<>(Object.class));
        return template;
    }

    @Bean
    public ReactiveRedisTemplate<String,Object> reactiveRedisTemplate(LettuceConnectionFactory connectionFactory, RedisSerializationContext<String,Object> serializationContext){
        return new ReactiveRedisTemplate<>(connectionFactory,serializationContext);
    }

    @Bean
    public RedisSerializationContext<String,Object> serializationContext(){
        return RedisSerializationContext.<String,Object>newSerializationContext(new GenericToStringSerializer<Object>(Object.class)).build();
    }
    
    @Bean
    public ReactiveStringRedisTemplate reactiveStringRedisTemplate(LettuceConnectionFactory connectionFactory) {
        RedisSerializationContext<String, String> serializationContext = RedisSerializationContext
            .<String, String>newSerializationContext(new StringRedisSerializer())
            .build();
        return new ReactiveStringRedisTemplate(connectionFactory, serializationContext);
    }
}
