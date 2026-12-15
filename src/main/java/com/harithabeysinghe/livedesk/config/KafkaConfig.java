package com.harithabeysinghe.livedesk.config;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.boot.kafka.autoconfigure.ConcurrentKafkaListenerContainerFactoryConfigurer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Configuration
public class KafkaConfig {

    private static final int PARTITIONS = 3;

    /**
     * Creates the CDC topics up front (keyed by primary key, so all changes to one row stay in order on one
     * partition) plus a dead-letter topic for each. Debezium then writes into the existing topics.
     */
    @Bean
    public KafkaAdmin.NewTopics cdcTopics(LiveDeskProperties properties) {
        LiveDeskProperties.Topics topics = properties.cdc().topics();
        List<NewTopic> all = new ArrayList<>();
        for (String topic : List.of(topics.customers(), topics.orders(), topics.articles(), topics.tickets())) {
            all.add(TopicBuilder.name(topic).partitions(PARTITIONS).replicas(1).build());
            all.add(TopicBuilder.name(LiveDeskProperties.Topics.deadLetter(topic)).partitions(PARTITIONS).replicas(1).build());
        }
        return new KafkaAdmin.NewTopics(all.toArray(NewTopic[]::new));
    }

    /**
     * Retries a failing record with exponential backoff (1s, 2s, 4s, 8s), then parks it on "&lt;topic&gt;.DLT"
     * so one poison message can't block its partition.
     */
    @Bean
    public CommonErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate) {
        var recoverer = new DeadLetterPublishingRecoverer(kafkaTemplate,
                (record, ex) -> new TopicPartition(LiveDeskProperties.Topics.deadLetter(record.topic()), -1));
        var backOff = new ExponentialBackOff(1_000L, 2.0);
        backOff.setMaxAttempts(4);
        var handler = new DefaultErrorHandler(recoverer, backOff);
        handler.setRetryListeners((record, ex, attempt) ->
                log.warn("Attempt {} failed for {}-{}@{}: {}", attempt, record.topic(), record.partition(),
                        record.offset(), ex.getMessage()));
        return handler;
    }

    /**
     * Ticket events call Claude, which takes seconds, so they get their own container with one consumer per
     * partition. Order and article changes run on the default containers and are never queued behind them.
     */
    @Bean
    public ConcurrentKafkaListenerContainerFactory<Object, Object> ticketListenerFactory(
            ConcurrentKafkaListenerContainerFactoryConfigurer configurer,
            ConsumerFactory<Object, Object> consumerFactory) {
        var factory = new ConcurrentKafkaListenerContainerFactory<Object, Object>();
        configurer.configure(factory, consumerFactory);
        factory.setConcurrency(PARTITIONS);
        return factory;
    }
}
