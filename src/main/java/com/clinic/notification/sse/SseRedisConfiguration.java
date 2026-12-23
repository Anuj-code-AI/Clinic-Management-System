package com.clinic.notification.sse;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.ChannelTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;

@Configuration
public class SseRedisConfiguration {

    public static final String CHANNEL = "clinic:sse:events:v1";

    @Bean
    public ChannelTopic clinicSseTopic() {
        return new ChannelTopic(CHANNEL);
    }

    @Bean
    public RedisMessageListenerContainer clinicSseListenerContainer(
            RedisConnectionFactory connectionFactory,
            SseRedisMessageListener listener,
            ChannelTopic clinicSseTopic
    ) {
        RedisMessageListenerContainer container = new RedisMessageListenerContainer();
        container.setConnectionFactory(connectionFactory);
        container.addMessageListener(listener, clinicSseTopic);
        return container;
    }
}
