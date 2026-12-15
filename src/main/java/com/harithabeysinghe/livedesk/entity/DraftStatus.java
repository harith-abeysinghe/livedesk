package com.harithabeysinghe.livedesk.entity;

public enum DraftStatus {
    /** Waiting for a support agent. */
    PENDING_APPROVAL,
    /** Approved (as drafted or edited) and written back to the shop as the ticket's reply. */
    SENT,
    /** Rejected by the agent; nothing was sent. */
    REJECTED
}
