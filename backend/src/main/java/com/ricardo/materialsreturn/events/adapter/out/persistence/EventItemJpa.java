package com.ricardo.materialsreturn.events.adapter.out.persistence;

import com.ricardo.materialsreturn.events.domain.EventItem;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

@Embeddable
public class EventItemJpa {

    @Column(name = "material_code", nullable = false, length = 100)
    private String materialCode;

    @Column(name = "received_quantity", nullable = false)
    private int receivedQuantity;

    @Column(name = "distributed_quantity", nullable = false)
    private int distributedQuantity;

    protected EventItemJpa() {
    }

    public EventItemJpa(EventItem item) {
        this.materialCode = item.getMaterialCode();
        this.receivedQuantity = item.getReceivedQuantity();
        this.distributedQuantity = item.getDistributedQuantity();
    }

    public EventItem toDomain() {
        return new EventItem(
                materialCode,
                receivedQuantity,
                distributedQuantity
        );
    }
}
