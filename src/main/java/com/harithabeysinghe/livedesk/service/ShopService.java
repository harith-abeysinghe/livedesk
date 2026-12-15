package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.ArticleRequestDto;
import com.harithabeysinghe.livedesk.dto.ArticleResponseDto;
import com.harithabeysinghe.livedesk.dto.CreateTicketRequestDto;
import com.harithabeysinghe.livedesk.dto.ShopOrderResponseDto;
import com.harithabeysinghe.livedesk.dto.TicketResponseDto;
import com.harithabeysinghe.livedesk.dto.UpdateOrderStatusRequestDto;

import java.util.List;

/**
 * Stands in for the shop's own back office in this demo. It writes straight to the shop tables, exactly like a
 * separate system would; LiveDesk only hears about those writes through Debezium.
 */
public interface ShopService {

    ShopOrderResponseDto getOrder(String orderId);

    ShopOrderResponseDto updateOrderStatus(String orderId, UpdateOrderStatusRequestDto request);

    List<ArticleResponseDto> listArticles();

    ArticleResponseDto createArticle(ArticleRequestDto request);

    ArticleResponseDto updateArticle(long articleId, ArticleRequestDto request);

    void deleteArticle(long articleId);

    TicketResponseDto createTicket(CreateTicketRequestDto request);

    /** Records an approved reply on the ticket and marks it answered. */
    void recordReply(long ticketId, String body, String sentBy);
}
