package com.ricardo.materialsreturn.events.adapter.in.web;

import com.ricardo.materialsreturn.events.domain.EventItem;

public record EventItemResponse(
        String materialCode,
        int receivedQuantity,
        int distributedQuantity,
        int returnQuantity
) {

    public static EventItemResponse from(EventItem item) {
        return new EventItemResponse(
                item.getMaterialCode(),
                item.getReceivedQuantity(),
                item.getDistributedQuantity(),
                item.getReturnQuantity()
        );
    }
}
