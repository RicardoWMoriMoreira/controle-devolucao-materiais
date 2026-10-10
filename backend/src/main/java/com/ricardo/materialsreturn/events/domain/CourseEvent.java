package com.ricardo.materialsreturn.events.domain;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

public final class CourseEvent {

    private final String number;
    private final UUID courseId;
    private final List<EventItem> items;
    private ReturnStatus returnStatus;

    public CourseEvent(String number, UUID courseId, List<EventItem> items) {
        if (number == null || number.isBlank()) {
            throw new IllegalArgumentException("Informe o numero do evento.");
        }

        if (courseId == null) {
            throw new IllegalArgumentException("Informe o curso do evento.");
        }

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Informe pelo menos um material.");
        }

        var codes = new HashSet<String>();

        for (EventItem item : items) {
            if (item == null) {
                throw new IllegalArgumentException("Item do evento invalido.");
            }

            if (!codes.add(item.getMaterialCode())) {
                throw new IllegalArgumentException("Nao repita materiais no evento.");
            }
        }

        this.number = number.strip();
        this.courseId = courseId;
        this.items = List.copyOf(items);
        this.returnStatus = items.stream()
                .allMatch(item -> item.getReturnQuantity() == 0)
                ? ReturnStatus.SEM_MATERIAIS_A_DEVOLVER
                : ReturnStatus.NAO_ENTREGUE;
    }

    public static CourseEvent restore(
            String number,
            UUID courseId,
            List<EventItem> items,
            ReturnStatus savedStatus
    ) {
        CourseEvent event = new CourseEvent(number, courseId, items);

        if (savedStatus == ReturnStatus.ENTREGUE) {
            event.confirmReturn();
        } else if (savedStatus != event.getReturnStatus()) {
            throw new IllegalArgumentException(
                    "Status salvo incompativel com as quantidades."
            );
        }

        return event;
    }

    public void reopenReturn() {
        if (returnStatus != ReturnStatus.ENTREGUE) {
            throw new IllegalStateException(
                    "Somente uma devolucao concluida pode ser reaberta."
            );
        }

        returnStatus = ReturnStatus.NAO_ENTREGUE;
    }

    public void confirmReturn() {
        if (returnStatus != ReturnStatus.NAO_ENTREGUE) {
            throw new IllegalStateException(
                    "O evento nao possui devolucao pendente."
            );
        }

        returnStatus = ReturnStatus.ENTREGUE;
    }

    public String getNumber() {
        return number;
    }

    public UUID getCourseId() {
        return courseId;
    }

    public List<EventItem> getItems() {
        return items;
    }

    public ReturnStatus getReturnStatus() {
        return returnStatus;
    }
}


