package com.harithabeysinghe.livedesk.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AnthropicConfig {

    /**
     * Reads credentials the standard way: ANTHROPIC_API_KEY, or the profile stored by `ant auth login`.
     * The SDK retries 429/5xx itself; anything still failing is retried by the Kafka error handler.
     */
    @Bean(destroyMethod = "close")
    public AnthropicClient anthropicClient() {
        return AnthropicOkHttpClient.fromEnv();
    }
}
