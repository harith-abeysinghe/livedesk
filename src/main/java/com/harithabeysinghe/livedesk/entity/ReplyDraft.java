package com.harithabeysinghe.livedesk.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

/** An AI-drafted reply to a support ticket. Nothing reaches the customer until an agent approves it. */
@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "reply_draft")
public class ReplyDraft {

    @Id
    private UUID id;

    @Column(name = "ticket_id", nullable = false, unique = true)
    private Long ticketId;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String subject;

    @Column(name = "customer_message", nullable = false, columnDefinition = "text")
    private String customerMessage;

    @Column(name = "draft_reply", columnDefinition = "text")
    private String draftReply;

    @Column(name = "final_reply", columnDefinition = "text")
    private String finalReply;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DraftStatus status;

    @Column(name = "ai_available", nullable = false)
    private boolean aiAvailable;

    private String confidence;

    @Column(name = "needs_human_attention", nullable = false)
    private boolean needsHumanAttention;

    @Column(name = "attention_reason", columnDefinition = "text")
    private String attentionReason;

    /** JSON arrays, serialized by the service layer. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private String citations;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "tool_calls", nullable = false)
    private String toolCalls;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "guardrail_flags", nullable = false)
    private String guardrailFlags;

    private String model;

    @Column(name = "generation_ms")
    private Long generationMs;

    @Column(name = "reviewed_by")
    private String reviewedBy;

    @Column(name = "review_note", columnDefinition = "text")
    private String reviewNote;

    @Column(nullable = false)
    private boolean edited;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "reviewed_at")
    private Instant reviewedAt;

    @Version
    private long version;
}
