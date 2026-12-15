package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.config.LiveDeskProperties;
import com.harithabeysinghe.livedesk.dto.CdcStatusDto;
import com.harithabeysinghe.livedesk.entity.DraftStatus;
import com.harithabeysinghe.livedesk.repository.ArticleIndexStateRepository;
import com.harithabeysinghe.livedesk.repository.CustomerSnapshotRepository;
import com.harithabeysinghe.livedesk.repository.OrderSnapshotRepository;
import com.harithabeysinghe.livedesk.repository.ReplyDraftRepository;
import com.harithabeysinghe.livedesk.service.CdcConnectorService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class CdcConnectorServiceImpl implements CdcConnectorService {

    private static final ParameterizedTypeReference<Map<String, Object>> JSON_MAP = new ParameterizedTypeReference<>() {
    };

    private final RestClient kafkaConnectRestClient;
    private final LiveDeskProperties properties;
    private final CustomerSnapshotRepository customerSnapshotRepository;
    private final OrderSnapshotRepository orderSnapshotRepository;
    private final ArticleIndexStateRepository articleIndexStateRepository;
    private final ReplyDraftRepository replyDraftRepository;

    @Override
    public boolean registerConnector() {
        LiveDeskProperties.Cdc cdc = properties.cdc();
        try {
            kafkaConnectRestClient.put()
                    .uri("/connectors/{name}/config", cdc.connectorName())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(connectorConfig(cdc))
                    .retrieve()
                    .toBodilessEntity();
            log.info("Debezium connector '{}' registered with Kafka Connect at {}", cdc.connectorName(), cdc.connectUrl());
            return true;
        } catch (RestClientException e) {
            log.info("Kafka Connect not ready yet ({}): {}", cdc.connectUrl(), e.getMessage());
            return false;
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public CdcStatusDto status() {
        String name = properties.cdc().connectorName();
        String state = "UNKNOWN";
        List<String> tasks = List.of();
        try {
            Map<String, Object> body = kafkaConnectRestClient.get()
                    .uri("/connectors/{name}/status", name)
                    .retrieve()
                    .body(JSON_MAP);
            if (body != null) {
                state = String.valueOf(((Map<String, Object>) body.get("connector")).get("state"));
                tasks = ((List<Map<String, Object>>) body.getOrDefault("tasks", List.of())).stream()
                        .map(task -> task.get("id") + ": " + task.get("state"))
                        .toList();
            }
        } catch (RestClientException e) {
            state = "UNREACHABLE (" + e.getMessage() + ")";
        }
        return new CdcStatusDto(name, state, tasks,
                customerSnapshotRepository.count(),
                orderSnapshotRepository.count(),
                articleIndexStateRepository.count(),
                replyDraftRepository.findByStatusOrderByCreatedAtAsc(DraftStatus.PENDING_APPROVAL).size());
    }

    /**
     * Debezium Postgres connector reading the WAL through the built-in pgoutput plugin.
     * ExtractNewRecordState flattens each event to the row itself plus __op / __source_ts_ms / __deleted,
     * and RegexRouter renames "shop.shop.orders" to "cdc.orders".
     */
    private static Map<String, String> connectorConfig(LiveDeskProperties.Cdc cdc) {
        String schema = "shop";
        Map<String, String> config = new LinkedHashMap<>();
        config.put("connector.class", "io.debezium.connector.postgresql.PostgresConnector");
        config.put("tasks.max", "1");
        config.put("plugin.name", "pgoutput");
        config.put("database.hostname", cdc.databaseHost());
        config.put("database.port", String.valueOf(cdc.databasePort()));
        config.put("database.user", cdc.databaseUser());
        config.put("database.password", cdc.databasePassword());
        config.put("database.dbname", cdc.databaseName());
        config.put("topic.prefix", cdc.topicPrefix());
        config.put("schema.include.list", schema);
        config.put("table.include.list", String.join(",",
                schema + ".customers", schema + ".orders", schema + ".help_articles", schema + ".support_tickets"));
        // Data minimisation: customer contact details never leave the shop database.
        config.put("column.exclude.list", schema + ".customers.email," + schema + ".customers.phone");
        config.put("publication.name", "livedesk_cdc");
        config.put("publication.autocreate.mode", "filtered");
        config.put("slot.name", "livedesk_cdc");
        config.put("snapshot.mode", "initial");
        config.put("decimal.handling.mode", "string");
        config.put("key.converter", "org.apache.kafka.connect.json.JsonConverter");
        config.put("key.converter.schemas.enable", "false");
        config.put("value.converter", "org.apache.kafka.connect.json.JsonConverter");
        config.put("value.converter.schemas.enable", "false");
        config.put("transforms", "unwrap,route");
        config.put("transforms.unwrap.type", "io.debezium.transforms.ExtractNewRecordState");
        config.put("transforms.unwrap.delete.tombstone.handling.mode", "rewrite");
        config.put("transforms.unwrap.add.fields", "op,source.ts_ms");
        config.put("transforms.route.type", "org.apache.kafka.connect.transforms.RegexRouter");
        config.put("transforms.route.regex", "^" + cdc.topicPrefix() + "\\." + schema + "\\.(.*)$");
        config.put("transforms.route.replacement", "cdc.$1");
        config.put("topic.creation.default.replication.factor", "1");
        config.put("topic.creation.default.partitions", "3");
        return config;
    }
}
