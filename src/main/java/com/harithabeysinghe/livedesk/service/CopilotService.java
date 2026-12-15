package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.CopilotAnswerDto;

public interface CopilotService {

    /**
     * Drafts a reply to a customer message from the help centre (RAG) and live order data (tool calls).
     *
     * @param customerId the verified customer, or null for a general question; order tools only see this
     *                   customer's orders
     */
    CopilotAnswerDto answer(Long customerId, String customerMessage);
}
