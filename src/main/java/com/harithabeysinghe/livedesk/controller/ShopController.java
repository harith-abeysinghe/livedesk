package com.harithabeysinghe.livedesk.controller;

import com.harithabeysinghe.livedesk.dto.ArticleRequestDto;
import com.harithabeysinghe.livedesk.dto.ArticleResponseDto;
import com.harithabeysinghe.livedesk.dto.CreateTicketRequestDto;
import com.harithabeysinghe.livedesk.dto.ShopOrderResponseDto;
import com.harithabeysinghe.livedesk.dto.TicketResponseDto;
import com.harithabeysinghe.livedesk.dto.UpdateOrderStatusRequestDto;
import com.harithabeysinghe.livedesk.service.ShopService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Shop (source system)",
        description = "Simulates the shop's own back office. These calls write to the shop tables only; LiveDesk sees the changes through Debezium CDC.")
@RestController
@RequestMapping("/api/shop")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shopService;

    @GetMapping("/orders/{orderId}")
    public ShopOrderResponseDto getOrder(@PathVariable String orderId) {
        return shopService.getOrder(orderId);
    }

    @Operation(summary = "Change an order's status in the shop database")
    @PatchMapping("/orders/{orderId}")
    public ShopOrderResponseDto updateOrder(@PathVariable String orderId,
                                            @Valid @RequestBody UpdateOrderStatusRequestDto request) {
        return shopService.updateOrderStatus(orderId, request);
    }

    @GetMapping("/articles")
    public List<ArticleResponseDto> listArticles() {
        return shopService.listArticles();
    }

    @PostMapping("/articles")
    @ResponseStatus(HttpStatus.CREATED)
    public ArticleResponseDto createArticle(@Valid @RequestBody ArticleRequestDto request) {
        return shopService.createArticle(request);
    }

    @Operation(summary = "Edit a help article; LiveDesk re-indexes it within seconds")
    @PutMapping("/articles/{articleId}")
    public ArticleResponseDto updateArticle(@PathVariable long articleId, @Valid @RequestBody ArticleRequestDto request) {
        return shopService.updateArticle(articleId, request);
    }

    @DeleteMapping("/articles/{articleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArticle(@PathVariable long articleId) {
        shopService.deleteArticle(articleId);
    }

    @Operation(summary = "Open a support ticket as a customer; LiveDesk drafts a reply for an agent to approve")
    @PostMapping("/tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponseDto createTicket(@Valid @RequestBody CreateTicketRequestDto request) {
        return shopService.createTicket(request);
    }
}
