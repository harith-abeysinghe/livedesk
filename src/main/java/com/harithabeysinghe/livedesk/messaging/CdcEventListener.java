package com.harithabeysinghe.livedesk.messaging;

import com.harithabeysinghe.livedesk.dto.ArticleChangeDto;
import com.harithabeysinghe.livedesk.dto.CdcChange;
import com.harithabeysinghe.livedesk.dto.CustomerChangeDto;
import com.harithabeysinghe.livedesk.dto.OrderChangeDto;
import com.harithabeysinghe.livedesk.dto.TicketChangeDto;
import com.harithabeysinghe.livedesk.service.CdcSyncService;
import com.harithabeysinghe.livedesk.service.KnowledgeBaseService;
import com.harithabeysinghe.livedesk.service.TicketDraftService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

/**
 * Consumes the Debezium change streams. Each topic has its own listener container, so a slow ticket
 * (which calls Claude) never delays order or article updates.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CdcEventListener {

    private final CdcSyncService cdcSyncService;
    private final KnowledgeBaseService knowledgeBaseService;
    private final TicketDraftService ticketDraftService;
    private final JsonMapper jsonMapper;
    private final MeterRegistry meterRegistry;

    @KafkaListener(id = "cdc-customers", topics = "${livedesk.cdc.topics.customers}")
    public void onCustomer(ConsumerRecord<String, String> record) {
        CustomerChangeDto change = parse(record, CustomerChangeDto.class);
        if (change != null) {
            cdcSyncService.applyCustomerChange(change);
        }
    }

    @KafkaListener(id = "cdc-orders", topics = "${livedesk.cdc.topics.orders}")
    public void onOrder(ConsumerRecord<String, String> record) {
        OrderChangeDto change = parse(record, OrderChangeDto.class);
        if (change != null) {
            cdcSyncService.applyOrderChange(change);
        }
    }

    @KafkaListener(id = "cdc-articles", topics = "${livedesk.cdc.topics.articles}")
    public void onArticle(ConsumerRecord<String, String> record) {
        ArticleChangeDto change = parse(record, ArticleChangeDto.class);
        if (change != null) {
            knowledgeBaseService.applyArticleChange(change);
        }
    }

    @KafkaListener(id = "cdc-tickets", topics = "${livedesk.cdc.topics.tickets}", containerFactory = "ticketListenerFactory")
    public void onTicket(ConsumerRecord<String, String> record) {
        TicketChangeDto change = parse(record, TicketChangeDto.class);
        if (change != null) {
            ticketDraftService.draftReplyForTicket(change);
        }
    }

    /** Returns null for tombstones. Records how far behind the source database this event arrived. */
    private <T extends CdcChange> T parse(ConsumerRecord<String, String> record, Class<T> type) {
        if (record.value() == null) {
            return null;
        }
        T change = jsonMapper.readValue(record.value(), type);
        if (change.sourceTsMs() != null && !"r".equals(change.op())) {
            // Snapshot reads ("r") carry the snapshot time, not a live commit, so they are left out of the lag metric.
            Timer.builder("livedesk.cdc.lag")
                    .description("Time from a commit in the shop database to LiveDesk receiving the change")
                    .tag("topic", record.topic())
                    .register(meterRegistry)
                    .record(Duration.ofMillis(Math.max(0, System.currentTimeMillis() - change.sourceTsMs())));
        }
        log.debug("{} op={} key={}", record.topic(), change.op(), record.key());
        return change;
    }
}
