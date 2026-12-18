package com.mishcon.portal.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;

class EventPublisherTest {
    @Test
    void doesNotContactKafkaWhenEventsAreDisabled() {
        KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
        EventPublisher publisher = new EventPublisher(kafka, new ObjectMapper(), "demo-service", false,
                new HttpEventRelay("", "token"));

        publisher.publish("portal.audit", null, Map.of("action", "test"));

        verifyNoInteractions(kafka);
    }

    @Test
    void postsMappedTopicsOverHttpWhenKafkaIsDisabled() throws Exception {
        BlockingQueue<String> received = new ArrayBlockingQueue<>(2);
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/internal/events/portal.provisioning.requested", ex -> {
            received.add(ex.getRequestHeaders().getFirst(BffClient.HEADER) + " "
                    + new String(ex.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            ex.sendResponseHeaders(202, -1);
            ex.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort()
                    + "/internal/events/portal.provisioning.requested";
            KafkaTemplate<String, String> kafka = mock(KafkaTemplate.class);
            EventPublisher publisher = new EventPublisher(kafka, new ObjectMapper(), "demo-service", false,
                    new HttpEventRelay("portal.provisioning.requested=" + url, "secret"));

            publisher.publish("portal.provisioning.requested", "REQ-1", Map.of("requestId", "REQ-1"));
            publisher.publish("portal.audit", null, Map.of("action", "dropped"));

            assertThat(received.poll(10, TimeUnit.SECONDS)).isEqualTo("secret {\"requestId\":\"REQ-1\"}");
            assertThat(received.poll(300, TimeUnit.MILLISECONDS)).isNull();
            verifyNoInteractions(kafka);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void parsesTopicTargets() {
        assertThat(HttpEventRelay.parse(" a=http://x/1 , b=http://y/2,bad,c="))
                .isEqualTo(Map.of("a", "http://x/1", "b", "http://y/2"));
    }
}
