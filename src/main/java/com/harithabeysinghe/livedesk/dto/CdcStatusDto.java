package com.harithabeysinghe.livedesk.dto;

import java.util.List;

/** Health of the CDC pipeline and what LiveDesk has synced so far. */
public record CdcStatusDto(String connectorName,
                           String connectorState,
                           List<String> taskStates,
                           long customersSynced,
                           long ordersSynced,
                           long articlesIndexed,
                           long draftsPending) {
}
