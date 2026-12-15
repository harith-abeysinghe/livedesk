package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.CdcStatusDto;

public interface CdcConnectorService {

    /** Creates or updates the Debezium connector (PUT is idempotent). Returns false if Kafka Connect is not reachable. */
    boolean registerConnector();

    CdcStatusDto status();
}
