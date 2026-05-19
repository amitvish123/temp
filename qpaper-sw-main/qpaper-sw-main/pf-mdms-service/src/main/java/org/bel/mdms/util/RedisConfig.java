package org.bel.mdms.util;


import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisSentinelConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.data.redis.listener.adapter.MessageListenerAdapter;
import org.springframework.data.redis.serializer.GenericToStringSerializer;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

@Configuration
public class RedisConfig {

    @Value("${spring.redis.sentinel.master}")
    private String master;

    @Value("${spring.redis.sentinel.nodes}")
    private String nodes;

    @Value("${spring.redis.password:}") // Default to empty if no password
    private String password;

    @Value("${redis.sentinelOrRedisOnly}")
    private String redismode;

    @Value("${spring.data.redis.port}")
    private int redisport;

    @Value("${spring.data.redis.host}")
    private String redishost;
    @Bean
    public RedisConnectionFactory redisConnectionFactory() {
        if ("sentinel".equalsIgnoreCase(redismode)) {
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

            return new LettuceConnectionFactory(sentinelConfig);
        }
        // Parse the sentinel nodes from the properties
        else {
            return new LettuceConnectionFactory(redishost, redisport);
        }
    }

    @Bean
    public StringRedisTemplate stringRedisTemplate(RedisConnectionFactory connectionFactory) {
        StringRedisTemplate template = new StringRedisTemplate(connectionFactory);
        template.setValueSerializer(new GenericToStringSerializer<>(Object.class));
        return template;
    }

}