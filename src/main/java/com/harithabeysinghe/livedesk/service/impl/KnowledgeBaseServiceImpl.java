package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.config.LiveDeskProperties;
import com.harithabeysinghe.livedesk.dto.ArticleChangeDto;
import com.harithabeysinghe.livedesk.dto.KnowledgeChunkDto;
import com.harithabeysinghe.livedesk.entity.ArticleIndexState;
import com.harithabeysinghe.livedesk.repository.ArticleIndexStateRepository;
import com.harithabeysinghe.livedesk.service.KnowledgeBaseService;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;
import org.springframework.ai.vectorstore.filter.FilterExpressionBuilder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class KnowledgeBaseServiceImpl implements KnowledgeBaseService {

    private static final String ARTICLE_ID = "articleId";

    private final VectorStore vectorStore;
    private final ArticleIndexStateRepository indexStateRepository;
    private final LiveDeskProperties properties;
    private final Timer indexFreshness;

    public KnowledgeBaseServiceImpl(VectorStore vectorStore,
                                    ArticleIndexStateRepository indexStateRepository,
                                    LiveDeskProperties properties,
                                    MeterRegistry meterRegistry) {
        this.vectorStore = vectorStore;
        this.indexStateRepository = indexStateRepository;
        this.properties = properties;
        this.indexFreshness = Timer.builder("livedesk.index.freshness")
                .description("Time from an article change committing in the shop database to it being searchable")
                .register(meterRegistry);
    }

    @Override
    @Transactional
    public void applyArticleChange(ArticleChangeDto change) {
        Optional<ArticleIndexState> state = indexStateRepository.findById(change.id());
        if (state.isPresent() && state.get().getSourceTsMs() > change.sourceTsOrZero()) {
            log.debug("Skipping stale article event for {}", change.id());
            return;
        }
        if (change.isDelete() || !Boolean.TRUE.equals(change.published())) {
            // A deleted or unpublished article must stop being answerable straight away.
            vectorStore.delete(byArticle(change.id()));
            state.ifPresent(indexStateRepository::delete);
            log.info("Article {} removed from the index ({})", change.id(), change.isDelete() ? "deleted" : "unpublished");
            recordFreshness(change.sourceTsOrZero());
            return;
        }

        String hash = sha256(change.title() + "\n" + change.body());
        if (state.isPresent() && state.get().getContentHash().equals(hash)) {
            // Only metadata changed (e.g. updated_at): the embeddings are still correct.
            state.get().setSourceTsMs(change.sourceTsOrZero());
            return;
        }

        List<String> chunks = chunk(change.body(), properties.knowledge().chunkMaxChars());
        List<Document> documents = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            documents.add(new Document(
                    UUID.nameUUIDFromBytes(("article:" + change.id() + ":" + i).getBytes(StandardCharsets.UTF_8)).toString(),
                    change.title() + "\n\n" + chunks.get(i),
                    Map.of(ARTICLE_ID, String.valueOf(change.id()),
                            "title", change.title(),
                            "category", change.category() == null ? "" : change.category(),
                            "chunkIndex", i)));
        }
        // Delete-then-add, so an article that got shorter doesn't leave old trailing chunks behind.
        vectorStore.delete(byArticle(change.id()));
        vectorStore.add(documents);

        ArticleIndexState updated = state.orElseGet(ArticleIndexState::new);
        updated.setArticleId(change.id());
        updated.setTitle(change.title());
        updated.setContentHash(hash);
        updated.setChunkCount(chunks.size());
        updated.setSourceTsMs(change.sourceTsOrZero());
        updated.setIndexedAt(Instant.now());
        indexStateRepository.save(updated);
        recordFreshness(change.sourceTsOrZero());
        log.info("Indexed article {} '{}' as {} chunk(s)", change.id(), change.title(), chunks.size());
    }

    @Override
    public List<KnowledgeChunkDto> search(String query, int topK) {
        return vectorStore.similaritySearch(SearchRequest.builder()
                        .query(query)
                        .topK(topK)
                        .similarityThreshold(properties.knowledge().minSimilarity())
                        .build())
                .stream()
                .map(doc -> new KnowledgeChunkDto(
                        Long.parseLong(String.valueOf(doc.getMetadata().get(ARTICLE_ID))),
                        String.valueOf(doc.getMetadata().get("title")),
                        ((Number) doc.getMetadata().getOrDefault("chunkIndex", 0)).intValue(),
                        doc.getText(),
                        doc.getScore() == null ? 0.0 : doc.getScore()))
                .toList();
    }

    private void recordFreshness(long sourceTsMs) {
        if (sourceTsMs > 0) {
            indexFreshness.record(Duration.ofMillis(Math.max(0, System.currentTimeMillis() - sourceTsMs)));
        }
    }

    private static Filter.Expression byArticle(long articleId) {
        return new FilterExpressionBuilder().eq(ARTICLE_ID, String.valueOf(articleId)).build();
    }

    /**
     * Splits on blank lines and packs paragraphs into chunks of at most {@code maxChars};
     * a single paragraph longer than that is split on sentence boundaries.
     */
    static List<String> chunk(String body, int maxChars) {
        List<String> pieces = new ArrayList<>();
        for (String paragraph : body.strip().split("\\R\\s*\\R")) {
            String p = paragraph.strip();
            if (p.length() <= maxChars) {
                pieces.add(p);
            } else {
                pieces.addAll(List.of(p.split("(?<=[.!?])\\s+")));
            }
        }
        List<String> chunks = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String piece : pieces) {
            if (piece.isEmpty()) {
                continue;
            }
            if (!current.isEmpty() && current.length() + piece.length() + 2 > maxChars) {
                chunks.add(current.toString());
                current.setLength(0);
            }
            if (!current.isEmpty()) {
                current.append("\n\n");
            }
            current.append(piece);
        }
        if (!current.isEmpty()) {
            chunks.add(current.toString());
        }
        return chunks;
    }

    private static String sha256(String text) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
