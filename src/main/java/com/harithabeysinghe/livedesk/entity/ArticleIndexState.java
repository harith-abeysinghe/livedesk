package com.harithabeysinghe.livedesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

/** What the vector index currently holds for one help article. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "article_index_state")
public class ArticleIndexState {

    @Id
    @Column(name = "article_id")
    private Long articleId;

    @Column(nullable = false)
    private String title;

    @Column(name = "content_hash", nullable = false, columnDefinition = "bpchar(64)")
    private String contentHash;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Column(name = "source_ts_ms", nullable = false)
    private long sourceTsMs;

    @Column(name = "indexed_at", nullable = false)
    private Instant indexedAt;
}
