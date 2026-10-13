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
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class EventReturnConcurrencyTest {

    @Autowired
    private EventRepository events;

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    private String number;
    private String code;
    private UUID courseId;
    private boolean workersStopped = true;

    @BeforeEach
    void createCommittedPendingEvent() {
        String database = jdbc.queryForObject(
                "select current_database()", String.class
        );
        assertEquals("materials_return_test", database,
                "Este teste deve executar somente no banco de testes.");

        String suffix = UUID.randomUUID().toString();
        number = "RETURN-" + suffix;
        code = "RETURN-" + suffix;
        courseId = UUID.randomUUID();

        transaction().executeWithoutResult(status -> {
            materials.save(new Material(
                    code,
                    "Material de teste de devolucao concorrente",
                    MaterialType.APOSTILA
            ));
            courses.save(new Course(
                    courseId,
                    "Curso de teste de devolucao concorrente",
                    List.of(code)
            ));
            events.save(new CourseEvent(
                    number,
                    courseId,
                    List.of(new EventItem(code, 20, 15))
            ));
        });

        assertEquals(
                ReturnStatus.NAO_ENTREGUE,
                events.findByNumber(number).orElseThrow().getReturnStatus()
        );
    }

    @AfterEach
    void removeOnlyTestData() {
        if (number == null) return;

        assertTrue(workersStopped,
                "Threads ainda ativas; dados mantidos para diagnostico.");

        transaction().executeWithoutResult(status -> {
            jdbc.update("delete from event_items where event_number = ?", number);
            jdbc.update("delete from course_events where number = ?", number);
            jdbc.update("delete from course_materials where course_id = ?", courseId);
            jdbc.update("delete from courses where id = ?", courseId);
            jdbc.update("delete from materials where code = ?", code);
        });
    }

    @Test
    void shouldAcceptOnlyOneConcurrentReturnConfirmation()
            throws Exception {
        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        workersStopped = false;

        try {
            var firstResult = executor.submit(
                    () -> attemptConfirmation(start)
            );
            var secondResult = executor.submit(
                    () -> attemptConfirmation(start)
            );

            boolean firstAccepted = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondAccepted = secondResult.get(30, TimeUnit.SECONDS);

            assertNotEquals(firstAccepted, secondAccepted,
                    "Exatamente uma confirmacao deve ser aceita.");

            CourseEvent stored = events.findByNumber(number).orElseThrow();

            assertEquals(number, stored.getNumber());
            assertEquals(courseId, stored.getCourseId());
            assertEquals(ReturnStatus.ENTREGUE, stored.getReturnStatus());
            assertEquals(1, stored.getItems().size());

            EventItem item = stored.getItems().getFirst();
            assertEquals(code, item.getMaterialCode());
            assertEquals(20, item.getReceivedQuantity());
            assertEquals(15, item.getDistributedQuantity());
            assertEquals(5, item.getReturnQuantity());

            assertFalse(events.confirmReturnIfPending(number),
                    "Uma nova confirmacao deve ser recusada.");
            assertEquals(
                    ReturnStatus.ENTREGUE,
                    events.findByNumber(number).orElseThrow().getReturnStatus()
            );
        } finally {
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(30, TimeUnit.SECONDS);
            assertTrue(workersStopped, "As threads devem encerrar ao final.");
        }
    }

    @Test
    void shouldAcceptOnlyOneConcurrentReturnReopening()
            throws Exception {
        assertTrue(events.confirmReturnIfPending(number));
        assertEquals(
                ReturnStatus.ENTREGUE,
                events.findByNumber(number).orElseThrow().getReturnStatus()
        );

        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        workersStopped = false;

        try {
            var firstResult = executor.submit(
                    () -> attemptReopening(start)
            );
            var secondResult = executor.submit(
                    () -> attemptReopening(start)
            );

            boolean firstAccepted = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondAccepted = secondResult.get(30, TimeUnit.SECONDS);

            assertNotEquals(firstAccepted, secondAccepted,
                    "Exatamente uma reabertura deve ser aceita.");

            CourseEvent stored = events.findByNumber(number).orElseThrow();

            assertEquals(number, stored.getNumber());
            assertEquals(courseId, stored.getCourseId());
            assertEquals(ReturnStatus.NAO_ENTREGUE, stored.getReturnStatus());
            assertEquals(1, stored.getItems().size());

            EventItem item = stored.getItems().getFirst();
            assertEquals(code, item.getMaterialCode());
            assertEquals(20, item.getReceivedQuantity());
            assertEquals(15, item.getDistributedQuantity());
            assertEquals(5, item.getReturnQuantity());

            assertFalse(events.reopenReturnIfDelivered(number),
                    "Uma nova reabertura deve ser recusada.");
            assertEquals(
                    ReturnStatus.NAO_ENTREGUE,
                    events.findByNumber(number).orElseThrow().getReturnStatus()
            );
        } finally {
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(30, TimeUnit.SECONDS);
            assertTrue(workersStopped, "As threads devem encerrar ao final.");
        }
    }

    private boolean attemptReopening(CyclicBarrier start) {
        return Boolean.TRUE.equals(transaction().execute(status -> {
            jdbc.execute("set local lock_timeout = '10s'");

            try {
                start.await(10, TimeUnit.SECONDS);
            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Falha ao sincronizar as transacoes.", exception
                );
            }

            return events.reopenReturnIfDelivered(number);
        }));
    }

    @Test
    void shouldPreserveConsistentStateWhenConfirmationRacesWithCorrection()
            throws Exception {
        CourseEvent original = events.findByNumber(number).orElseThrow();
        CourseEvent corrected = CourseEvent.restore(
                original.getNumber(),
                original.getCourseId(),
                original.getItems(),
                original.getReturnStatus()
        );
        corrected.correctQuantities(code, 22, 16);

        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        workersStopped = false;

        try {
            var confirmationResult = executor.submit(
                    () -> attemptConfirmation(start)
            );
            var correctionResult = executor.submit(
                    () -> attemptCorrection(original, corrected, start)
            );

            boolean confirmationAccepted =
                    confirmationResult.get(30, TimeUnit.SECONDS);
            boolean correctionAccepted =
                    correctionResult.get(30, TimeUnit.SECONDS);

            assertTrue(confirmationAccepted,
                    "A confirmacao deve ser aceita em ambas as ordens.");

            CourseEvent stored = events.findByNumber(number).orElseThrow();

            assertEquals(number, stored.getNumber());
            assertEquals(courseId, stored.getCourseId());
            assertEquals(ReturnStatus.ENTREGUE, stored.getReturnStatus());
            assertEquals(1, stored.getItems().size());

            EventItem item = stored.getItems().getFirst();
            assertEquals(code, item.getMaterialCode());
            assertEquals(
                    correctionAccepted ? 22 : 20,
                    item.getReceivedQuantity()
            );
            assertEquals(
                    correctionAccepted ? 16 : 15,
                    item.getDistributedQuantity()
            );
            assertEquals(
                    correctionAccepted ? 6 : 5,
                    item.getReturnQuantity()
            );

            assertEquals(ReturnStatus.NAO_ENTREGUE, original.getReturnStatus());
            assertEquals(20,
                    original.getItems().getFirst().getReceivedQuantity());
            assertEquals(15,
                    original.getItems().getFirst().getDistributedQuantity());

            assertFalse(events.confirmReturnIfPending(number),
                    "O evento entregue nao deve aceitar outra confirmacao.");
            assertFalse(events.correctIfUnchanged(original, corrected),
                    "A correcao baseada no estado pendente deve ser recusada.");

            CourseEvent afterRejectedAttempts =
                    events.findByNumber(number).orElseThrow();

            assertEquals(ReturnStatus.ENTREGUE,
                    afterRejectedAttempts.getReturnStatus());
            assertEquals(item.getReceivedQuantity(),
                    afterRejectedAttempts.getItems().getFirst().getReceivedQuantity());
            assertEquals(item.getDistributedQuantity(),
                    afterRejectedAttempts.getItems().getFirst().getDistributedQuantity());
        } finally {
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(30, TimeUnit.SECONDS);
            assertTrue(workersStopped, "As threads devem encerrar ao final.");
        }
    }

    private boolean attemptCorrection(
            CourseEvent original,
            CourseEvent corrected,
            CyclicBarrier start
    ) {
        return Boolean.TRUE.equals(transaction().execute(status -> {
            jdbc.execute("set local lock_timeout = '10s'");

            try {
                start.await(10, TimeUnit.SECONDS);
            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Falha ao sincronizar as transacoes.", exception
                );
            }

            return events.correctIfUnchanged(original, corrected);
        }));
    }

    private boolean attemptConfirmation(CyclicBarrier start) {
        return Boolean.TRUE.equals(transaction().execute(status -> {
            jdbc.execute("set local lock_timeout = '10s'");

            try {
                start.await(10, TimeUnit.SECONDS);
            } catch (Exception exception) {
                throw new IllegalStateException(
                        "Falha ao sincronizar as transacoes.", exception
                );
            }

            return events.confirmReturnIfPending(number);
        }));
    }

    private TransactionTemplate transaction() {
        var template = new TransactionTemplate(transactionManager);
        template.setTimeout(25);
        return template;
    }
}
