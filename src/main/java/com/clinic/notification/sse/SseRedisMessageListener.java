package com.clinic.notification.sse;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class SseRedisMessageListener implements MessageListener {

    private final ObjectMapper objectMapper;
    private final ClinicSseService clinicSseService;

    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            SseBroadcast broadcast = objectMapper.readValue(
                    message.getBody(), SseBroadcast.class
            );
            clinicSseService.deliverLocally(broadcast);
        } catch (Exception exception) {
            log.error("Could not process clinic SSE Redis message", exception);
        }
    }
}
