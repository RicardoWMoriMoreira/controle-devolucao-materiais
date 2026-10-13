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
class EventCorrectionConcurrencyTest {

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
    private CourseEvent original;
    private boolean workersStopped = true;

    @BeforeEach
    void createCommittedEvent() {
        String database = jdbc.queryForObject(
                "select current_database()", String.class
        );
        assertEquals("materials_return_test", database,
                "Este teste deve executar somente no banco de testes.");

        String id = UUID.randomUUID().toString();
        number = "CONCURRENT-" + id;
        code = "CONCURRENT-" + id;
        courseId = UUID.randomUUID();

        transaction().executeWithoutResult(status -> {
            materials.save(new Material(
                    code, "Material de teste concorrente", MaterialType.APOSTILA
            ));
            courses.save(new Course(
                    courseId, "Curso de teste concorrente", List.of(code)
            ));
            events.save(new CourseEvent(
                    number, courseId, List.of(new EventItem(code, 20, 11))
            ));
        });

        original = events.findByNumber(number).orElseThrow();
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
    void shouldAcceptOnlyOneConcurrentCorrectionFromSameSnapshot()
            throws Exception {
        var first = copyOriginal();
        first.correctQuantities(code, 20, 15);

        var second = copyOriginal();
        second.correctQuantities(code, 20, 12);

        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        workersStopped = false;

        try {
            var firstResult = executor.submit(
                    () -> attemptCorrection(first, start)
            );
            var secondResult = executor.submit(
                    () -> attemptCorrection(second, start)
            );

            boolean firstAccepted = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondAccepted = secondResult.get(30, TimeUnit.SECONDS);

            assertNotEquals(firstAccepted, secondAccepted,
                    "Exatamente uma correcao deve ser aceita.");

            var stored = events.findByNumber(number).orElseThrow();
            int expectedDistributed = firstAccepted ? 15 : 12;

            assertEquals(courseId, stored.getCourseId());
            assertEquals(ReturnStatus.NAO_ENTREGUE, stored.getReturnStatus());
            assertEquals(1, stored.getItems().size());
            assertEquals(code, stored.getItems().getFirst().getMaterialCode());
            assertEquals(20, stored.getItems().getFirst().getReceivedQuantity());
            assertEquals(expectedDistributed,
                    stored.getItems().getFirst().getDistributedQuantity());
            assertEquals(20 - expectedDistributed,
                    stored.getItems().getFirst().getReturnQuantity());

            assertEquals(11,
                    original.getItems().getFirst().getDistributedQuantity());
        } finally {
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(30, TimeUnit.SECONDS);
            assertTrue(workersStopped, "As threads devem encerrar ao final.");
        }
    }

    private boolean attemptCorrection(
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

    private CourseEvent copyOriginal() {
        return CourseEvent.restore(
                original.getNumber(),
                original.getCourseId(),
                original.getItems(),
                original.getReturnStatus()
        );
    }

    private TransactionTemplate transaction() {
        var template = new TransactionTemplate(transactionManager);
        template.setTimeout(25);
        return template;
    }
}
