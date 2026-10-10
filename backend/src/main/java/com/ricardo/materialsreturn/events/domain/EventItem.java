package com.ricardo.materialsreturn.events.domain;

public final class EventItem {

    private final String materialCode;
    private final int receivedQuantity;
    private final int distributedQuantity;

    public EventItem(
            String materialCode,
            int receivedQuantity,
            int distributedQuantity
    ) {
        if (materialCode == null || materialCode.isBlank()) {
            throw new IllegalArgumentException("Informe o codigo do material.");
        }

        if (materialCode.strip().length() > 100) {
            throw new IllegalArgumentException("Codigo de material muito longo.");
        }

        if (receivedQuantity < 0 || distributedQuantity < 0) {
            throw new IllegalArgumentException("Quantidades nao podem ser negativas.");
        }

        if (distributedQuantity > receivedQuantity) {
            throw new IllegalArgumentException(
                    "A quantidade entregue aos alunos nao pode superar a recebida."
            );
        }

        this.materialCode = materialCode.strip();
        this.receivedQuantity = receivedQuantity;
        this.distributedQuantity = distributedQuantity;
    }

    public String getMaterialCode() {
        return materialCode;
    }

    public int getReceivedQuantity() {
        return receivedQuantity;
    }

    public int getDistributedQuantity() {
        return distributedQuantity;
    }

    public int getReturnQuantity() {
        return receivedQuantity - distributedQuantity;
    }
}
