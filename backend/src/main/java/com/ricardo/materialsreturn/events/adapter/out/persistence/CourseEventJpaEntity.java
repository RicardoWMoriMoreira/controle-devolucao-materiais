package com.ricardo.materialsreturn.events.adapter.out.persistence;

import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "course_events")
public class CourseEventJpaEntity {

    @Id
    @Column(name = "number", nullable = false, columnDefinition = "text")
    private String number;

    @Column(name = "course_id", nullable = false)
    private UUID courseId;

    @Enumerated(EnumType.STRING)
    @Column(name = "return_status", nullable = false, length = 30)
    private ReturnStatus returnStatus;

    @ElementCollection
    @CollectionTable(
            name = "event_items",
            joinColumns = @JoinColumn(name = "event_number")
    )
    private List<EventItemJpa> items = new ArrayList<>();

    protected CourseEventJpaEntity() {
    }

    public CourseEventJpaEntity(CourseEvent event) {
        this.number = event.getNumber();
        this.courseId = event.getCourseId();
        this.returnStatus = event.getReturnStatus();

        this.items = new ArrayList<>(
                event.getItems().stream()
                        .map(EventItemJpa::new)
                        .toList()
        );
    }

    public CourseEvent toDomain() {
        return CourseEvent.restore(
                number,
                courseId,
                items.stream()
                        .map(EventItemJpa::toDomain)
                        .toList(),
                returnStatus
        );
    }

    public void applyCorrection(CourseEvent correctedEvent) {
        if (!number.equals(correctedEvent.getNumber())
                || !courseId.equals(correctedEvent.getCourseId())) {
            throw new IllegalArgumentException(
                    "A correcao deve pertencer ao mesmo evento e curso."
            );
        }

        var correctedItems = correctedEvent.getItems().stream()
                .map(EventItemJpa::new)
                .toList();

        items.clear();
        items.addAll(correctedItems);
        returnStatus = correctedEvent.getReturnStatus();
    }
}
