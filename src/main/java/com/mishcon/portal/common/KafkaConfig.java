package com.mishcon.portal.common;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.mishcon.portal.common.events.Topics;
import java.util.ArrayList;
import java.util.List;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DeserializationException;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * Kafka set-up shared by every service: the portal topics (and their dead-letter topics) are
 * created on start-up, and a listener that keeps failing is retried with back-off and then
 * parked on {@code <topic>.DLT} so one bad message cannot block the partition.
 */
@Configuration
@ConditionalOnProperty(name = "portal.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConfig {

    @Bean
    KafkaAdmin.NewTopics portalTopics(@Value("${portal.kafka.partitions:3}") int partitions,
                                      @Value("${portal.kafka.replication-factor:1}") short replicas) {
        List<NewTopic> topics = new ArrayList<>();
        for (String t : Topics.ALL) {
            topics.add(TopicBuilder.name(t).partitions(partitions).replicas(replicas).build());
            topics.add(TopicBuilder.name(t + Topics.DLT_SUFFIX).partitions(1).replicas(replicas).build());
        }
        return new KafkaAdmin.NewTopics(topics.toArray(NewTopic[]::new));
    }

    /** Picked up by Spring Boot for every {@code @KafkaListener}. */
    @Bean
    CommonErrorHandler portalKafkaErrorHandler(KafkaTemplate<?, ?> template) {
        DeadLetterPublishingRecoverer dlt = new DeadLetterPublishingRecoverer(template,
                (record, e) -> new TopicPartition(record.topic() + Topics.DLT_SUFFIX, -1));
        ExponentialBackOffWithMaxRetries backOff = new ExponentialBackOffWithMaxRetries(5);
        backOff.setInitialInterval(500);
        backOff.setMultiplier(2);
        DefaultErrorHandler handler = new DefaultErrorHandler(dlt, backOff);
        // A message that is not valid JSON will never succeed: dead-letter it straight away.
        handler.addNotRetryableExceptions(JsonProcessingException.class, DeserializationException.class);
        return handler;
    }
}
