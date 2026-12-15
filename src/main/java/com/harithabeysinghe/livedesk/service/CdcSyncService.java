package com.harithabeysinghe.livedesk.service;

import com.harithabeysinghe.livedesk.dto.CustomerChangeDto;
import com.harithabeysinghe.livedesk.dto.OrderChangeDto;

/** Applies CDC events to LiveDesk's read models. */
public interface CdcSyncService {

    void applyCustomerChange(CustomerChangeDto change);

    void applyOrderChange(OrderChangeDto change);
}
