package com.mishcon.portal.common;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class EventPublisherTest {
    @Test
    void doesNotContactKafkaWhenEventsAreDisabled() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        EventPublisher publisher = new EventPublisher(kafka, new ObjectMapper(), "demo-service", false);

        publisher.publish("portal.audit", null, Map.of("action", "test"));

        verifyNoInteractions(kafka);
    }
}
