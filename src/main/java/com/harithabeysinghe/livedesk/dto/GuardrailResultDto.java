package com.harithabeysinghe.livedesk.dto;

import java.util.List;

/**
 * Result of the input guardrails.
 *
 * @param redactedText       the customer message with emails, phone and card numbers replaced by placeholders
 * @param flags              human-readable findings, e.g. "Redacted 1 email address"
 * @param injectionSuspected true when the message looks like an attempt to instruct the model
 */
public record GuardrailResultDto(String redactedText, List<String> flags, boolean injectionSuspected) {
}
