package com.harithabeysinghe.livedesk.service.impl;

import com.harithabeysinghe.livedesk.dto.ArticleRequestDto;
import com.harithabeysinghe.livedesk.dto.ArticleResponseDto;
import com.harithabeysinghe.livedesk.dto.CreateTicketRequestDto;
import com.harithabeysinghe.livedesk.dto.ShopOrderResponseDto;
import com.harithabeysinghe.livedesk.dto.TicketResponseDto;
import com.harithabeysinghe.livedesk.dto.UpdateOrderStatusRequestDto;
import com.harithabeysinghe.livedesk.entity.HelpArticle;
import com.harithabeysinghe.livedesk.entity.ShopOrder;
import com.harithabeysinghe.livedesk.entity.SupportTicket;
import com.harithabeysinghe.livedesk.entity.TicketReply;
import com.harithabeysinghe.livedesk.exception.NotFoundException;
import com.harithabeysinghe.livedesk.repository.CustomerRepository;
import com.harithabeysinghe.livedesk.repository.HelpArticleRepository;
import com.harithabeysinghe.livedesk.repository.ShopOrderRepository;
import com.harithabeysinghe.livedesk.repository.SupportTicketRepository;
import com.harithabeysinghe.livedesk.repository.TicketReplyRepository;
import com.harithabeysinghe.livedesk.service.ShopService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class ShopServiceImpl implements ShopService {

    private final ShopOrderRepository orderRepository;
    private final HelpArticleRepository articleRepository;
    private final SupportTicketRepository ticketRepository;
    private final TicketReplyRepository replyRepository;
    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public ShopOrderResponseDto getOrder(String orderId) {
        return toDto(findOrder(orderId));
    }

    @Override
    @Transactional
    public ShopOrderResponseDto updateOrderStatus(String orderId, UpdateOrderStatusRequestDto request) {
        ShopOrder order = findOrder(orderId);
        Instant now = Instant.now();
        order.setStatus(request.status());
        if (request.carrier() != null) {
            order.setCarrier(request.carrier());
        }
        if (request.trackingNumber() != null) {
            order.setTrackingNumber(request.trackingNumber());
        }
        if (request.expectedDelivery() != null) {
            order.setExpectedDelivery(request.expectedDelivery());
        }
        if ("DELIVERED".equals(request.status()) && order.getDeliveredAt() == null) {
            order.setDeliveredAt(now);
        }
        order.setUpdatedAt(now);
        log.info("Shop: order {} set to {}", orderId, request.status());
        return toDto(order);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticleResponseDto> listArticles() {
        return articleRepository.findAll(Sort.by("id")).stream().map(ShopServiceImpl::toDto).toList();
    }

    @Override
    @Transactional
    public ArticleResponseDto createArticle(ArticleRequestDto request) {
        HelpArticle article = new HelpArticle();
        apply(article, request);
        return toDto(articleRepository.save(article));
    }

    @Override
    @Transactional
    public ArticleResponseDto updateArticle(long articleId, ArticleRequestDto request) {
        HelpArticle article = articleRepository.findById(articleId)
                .orElseThrow(() -> new NotFoundException("Article " + articleId + " not found"));
        apply(article, request);
        log.info("Shop: article {} '{}' updated", articleId, article.getTitle());
        return toDto(article);
    }

    @Override
    @Transactional
    public void deleteArticle(long articleId) {
        if (!articleRepository.existsById(articleId)) {
            throw new NotFoundException("Article " + articleId + " not found");
        }
        articleRepository.deleteById(articleId);
        log.info("Shop: article {} deleted", articleId);
    }

    @Override
    @Transactional
    public TicketResponseDto createTicket(CreateTicketRequestDto request) {
        if (!customerRepository.existsById(request.customerId())) {
            throw new NotFoundException("Customer " + request.customerId() + " not found");
        }
        Instant now = Instant.now();
        SupportTicket ticket = new SupportTicket();
        ticket.setCustomerId(request.customerId());
        ticket.setSubject(request.subject().strip());
        ticket.setBody(request.body().strip());
        ticket.setStatus(SupportTicket.STATUS_OPEN);
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        SupportTicket saved = ticketRepository.save(ticket);
        log.info("Shop: ticket {} opened by customer {}", saved.getId(), saved.getCustomerId());
        return new TicketResponseDto(saved.getId(), saved.getCustomerId(), saved.getSubject(), saved.getStatus(),
                saved.getCreatedAt());
    }

    @Override
    @Transactional
    public void recordReply(long ticketId, String body, String sentBy) {
        SupportTicket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new NotFoundException("Ticket " + ticketId + " not found"));
        Instant now = Instant.now();
        TicketReply reply = new TicketReply();
        reply.setTicketId(ticketId);
        reply.setBody(body);
        reply.setSentBy(sentBy);
        reply.setSentAt(now);
        replyRepository.save(reply);
        ticket.setStatus(SupportTicket.STATUS_ANSWERED);
        ticket.setUpdatedAt(now);
    }

    private ShopOrder findOrder(String orderId) {
        return orderRepository.findById(orderId.strip().toUpperCase(Locale.ROOT))
                .orElseThrow(() -> new NotFoundException("Order " + orderId + " not found"));
    }

    private static void apply(HelpArticle article, ArticleRequestDto request) {
        article.setTitle(request.title().strip());
        article.setCategory(request.category().strip());
        article.setBody(request.body().strip());
        article.setPublished(request.published() == null || request.published());
        article.setUpdatedAt(Instant.now());
    }

    private static ShopOrderResponseDto toDto(ShopOrder o) {
        return new ShopOrderResponseDto(o.getId(), o.getCustomerId(), o.getStatus(), o.getTotalAmount(), o.getCurrency(),
                o.getCarrier(), o.getTrackingNumber(), o.getExpectedDelivery(), o.getDeliveredAt(), o.getUpdatedAt());
    }

    private static ArticleResponseDto toDto(HelpArticle a) {
        return new ArticleResponseDto(a.getId(), a.getTitle(), a.getCategory(), a.getBody(), a.isPublished(),
                a.getUpdatedAt());
    }
}
