package com.harithabeysinghe.livedesk.dto;

/** A backend tool Claude called while answering, kept for the audit trail shown to the agent. */
public record ToolCallDto(String name, String input, String result, boolean error, long durationMs) {
}
