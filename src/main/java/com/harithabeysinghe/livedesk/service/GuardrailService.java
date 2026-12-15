package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.GuardrailResultDto;

import java.util.List;

public interface GuardrailService {

    /** Redacts personal data from a customer message and checks it for prompt-injection attempts. */
    GuardrailResultDto inspectInput(String customerMessage);

    /** Checks a drafted reply before a human sees it; returns findings (empty when clean). */
    List<String> inspectOutput(String reply);
}
