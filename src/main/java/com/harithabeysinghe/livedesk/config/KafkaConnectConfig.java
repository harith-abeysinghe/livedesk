package com.harithabeysinghe.livedesk.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class KafkaConnectConfig {

    /** REST client for the Kafka Connect worker that runs the Debezium connector. */
    @Bean
    public RestClient kafkaConnectRestClient(RestClient.Builder builder, LiveDeskProperties properties) {
        var requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        requestFactory.setReadTimeout(Duration.ofSeconds(30));
        return builder.baseUrl(properties.cdc().connectUrl()).requestFactory(requestFactory).build();
    }
}
