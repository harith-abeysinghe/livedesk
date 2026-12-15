package com.harithabeysinghe.livedesk.controller;

import com.harithabeysinghe.livedesk.dto.CdcStatusDto;
import com.harithabeysinghe.livedesk.service.CdcConnectorService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "CDC pipeline")
@RestController
@RequestMapping("/api/cdc")
@RequiredArgsConstructor
public class CdcController {

    private final CdcConnectorService cdcConnectorService;

    @Operation(summary = "Debezium connector state and how much LiveDesk has synced")
    @GetMapping("/status")
    public CdcStatusDto status() {
        return cdcConnectorService.status();
    }
}
