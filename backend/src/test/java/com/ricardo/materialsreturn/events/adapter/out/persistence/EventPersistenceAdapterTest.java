package com.ricardo.materialsreturn.events.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import com.ricardo.materialsreturn.events.application.port.out.EventRepository;
import com.ricardo.materialsreturn.events.domain.CourseEvent;
import com.ricardo.materialsreturn.events.domain.EventItem;
import com.ricardo.materialsreturn.events.domain.ReturnStatus;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class EventPersistenceAdapterTest {

    @Autowired
    private EventRepository events;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private EntityManager entityManager;

    private String createEvent(int distributed) {
        String code = "IT-" + UUID.randomUUID();
        String number = "IT-" + UUID.randomUUID();
        UUID courseId = UUID.randomUUID();

        materials.save(new Material(code, "Apostila", MaterialType.APOSTILA));
        courses.save(new Course(courseId, "Curso de teste", List.of(code)));

        events.save(new CourseEvent(
                number, courseId,
                List.of(new EventItem(code, 20, distributed))
        ));

        entityManager.clear();
        return number;
    }

    @Test
    void shouldPersistQuantitiesAndFilterPendingEvent() {
        String number = createEvent(11);

        var restored = events.findByNumber(number).orElseThrow();

        assertTrue(events.existsByNumber(number));
        assertEquals(ReturnStatus.NAO_ENTREGUE, restored.getReturnStatus());
        assertEquals(20, restored.getItems().getFirst().getReceivedQuantity());
        assertEquals(11, restored.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, restored.getItems().getFirst().getReturnQuantity());

        assertTrue(events.findAll(null).stream()
                .anyMatch(event -> event.getNumber().equals(number)));
        assertTrue(events.findAll(ReturnStatus.NAO_ENTREGUE).stream()
                .anyMatch(event -> event.getNumber().equals(number)));
        assertFalse(events.findAll(ReturnStatus.ENTREGUE).stream()
                .anyMatch(event -> event.getNumber().equals(number)));
    }

    @Test
    void shouldConfirmAndReopenReturnPreservingQuantities() {
        String number = createEvent(11);

        assertTrue(events.confirmReturnIfPending(number));
        entityManager.clear();

        var delivered = events.findByNumber(number).orElseThrow();
        assertEquals(ReturnStatus.ENTREGUE, delivered.getReturnStatus());
        assertEquals(9, delivered.getItems().getFirst().getReturnQuantity());
        assertFalse(events.confirmReturnIfPending(number));

        assertTrue(events.findAll(ReturnStatus.ENTREGUE).stream()
                .anyMatch(event -> event.getNumber().equals(number)));

        assertTrue(events.reopenReturnIfDelivered(number));
        entityManager.clear();

        var reopened = events.findByNumber(number).orElseThrow();
        assertEquals(ReturnStatus.NAO_ENTREGUE, reopened.getReturnStatus());
        assertEquals(9, reopened.getItems().getFirst().getReturnQuantity());
        assertFalse(events.reopenReturnIfDelivered(number));
    }

    @Test
    void shouldPreserveStatusWhenThereAreNoMaterialsToReturn() {
        String number = createEvent(20);

        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                events.findByNumber(number).orElseThrow().getReturnStatus()
        );
        assertFalse(events.confirmReturnIfPending(number));
        assertFalse(events.reopenReturnIfDelivered(number));

        entityManager.clear();

        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                events.findByNumber(number).orElseThrow().getReturnStatus()
        );
    }

    @Test
    void shouldPersistCorrectedQuantitiesAndRecalculateReturn() {
        String number = createEvent(11);
        var original = events.findByNumber(number).orElseThrow();
        var corrected = CourseEvent.restore(
                original.getNumber(),
                original.getCourseId(),
                original.getItems(),
                original.getReturnStatus()
        );
        String code = original.getItems().getFirst().getMaterialCode();

        corrected.correctQuantities(code, 20, 15);

        assertTrue(events.correctIfUnchanged(original, corrected));
        entityManager.clear();

        var restored = events.findByNumber(number).orElseThrow();
        assertEquals(15, restored.getItems().getFirst().getDistributedQuantity());
        assertEquals(5, restored.getItems().getFirst().getReturnQuantity());
        assertEquals(ReturnStatus.NAO_ENTREGUE, restored.getReturnStatus());

        var completed = CourseEvent.restore(
                restored.getNumber(), restored.getCourseId(),
                restored.getItems(), restored.getReturnStatus()
        );
        completed.correctQuantities(code, 20, 20);

        assertTrue(events.correctIfUnchanged(restored, completed));
        entityManager.clear();

        var withoutReturn = events.findByNumber(number).orElseThrow();
        assertEquals(0, withoutReturn.getItems().getFirst().getReturnQuantity());
        assertEquals(
                ReturnStatus.SEM_MATERIAIS_A_DEVOLVER,
                withoutReturn.getReturnStatus()
        );
    }

    @Test
    void shouldRejectCorrectionUsingOutdatedQuantities() {
        String number = createEvent(11);
        var original = events.findByNumber(number).orElseThrow();
        String code = original.getItems().getFirst().getMaterialCode();

        var firstCorrection = CourseEvent.restore(
                original.getNumber(), original.getCourseId(),
                original.getItems(), original.getReturnStatus()
        );
        firstCorrection.correctQuantities(code, 20, 15);

        var outdatedCorrection = CourseEvent.restore(
                original.getNumber(), original.getCourseId(),
                original.getItems(), original.getReturnStatus()
        );
        outdatedCorrection.correctQuantities(code, 20, 12);

        assertTrue(events.correctIfUnchanged(original, firstCorrection));
        entityManager.clear();

        assertFalse(events.correctIfUnchanged(original, outdatedCorrection));
        entityManager.clear();

        var restored = events.findByNumber(number).orElseThrow();
        assertEquals(15, restored.getItems().getFirst().getDistributedQuantity());
        assertEquals(5, restored.getItems().getFirst().getReturnQuantity());
    }

    @Test
    void shouldRejectCorrectionWhenReturnStatusChanged() {
        String number = createEvent(11);
        var original = events.findByNumber(number).orElseThrow();

        var corrected = CourseEvent.restore(
                original.getNumber(), original.getCourseId(),
                original.getItems(), original.getReturnStatus()
        );
        corrected.correctQuantities(
                original.getItems().getFirst().getMaterialCode(), 20, 15
        );

        assertTrue(events.confirmReturnIfPending(number));
        entityManager.clear();

        assertFalse(events.correctIfUnchanged(original, corrected));
        entityManager.clear();

        var restored = events.findByNumber(number).orElseThrow();
        assertEquals(ReturnStatus.ENTREGUE, restored.getReturnStatus());
        assertEquals(11, restored.getItems().getFirst().getDistributedQuantity());
        assertEquals(9, restored.getItems().getFirst().getReturnQuantity());
    }
}
