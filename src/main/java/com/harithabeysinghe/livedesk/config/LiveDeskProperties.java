package com.harithabeysinghe.livedesk.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "livedesk")
public record LiveDeskProperties(Cdc cdc, Knowledge knowledge, Ai ai) {

    public record Cdc(boolean registerConnector,
                      String connectUrl,
                      String connectorName,
                      String databaseHost,
                      int databasePort,
                      String databaseName,
                      String databaseUser,
                      String databasePassword,
                      String topicPrefix,
                      Topics topics) {
    }

    public record Topics(String customers, String orders, String articles, String tickets) {

        public static String deadLetter(String topic) {
            return topic + ".DLT";
        }
    }

    public record Knowledge(int chunkMaxChars, int topK, double minSimilarity) {
    }

    public record Ai(boolean enabled, String model, String effort, long maxTokens, int maxToolRounds) {
    }
}
