package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.HashSet;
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
class CourseCompositionConcurrencyTest {

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Autowired
    private JdbcTemplate jdbc;

    private UUID courseId;
    private List<String> codes;
    private Course original;
    private boolean workersStopped = true;

    @BeforeEach
    void createCommittedCourse() {
        String database = jdbc.queryForObject(
                "select current_database()", String.class
        );
        assertEquals("materials_return_test", database,
                "Este teste deve executar somente no banco de testes.");

        String suffix = UUID.randomUUID().toString();
        codes = List.of(
                "COMP-A-" + suffix,
                "COMP-B-" + suffix,
                "COMP-C-" + suffix
        );
        courseId = UUID.randomUUID();

        transaction().executeWithoutResult(status -> {
            for (String code : codes) {
                materials.save(new Material(
                        code,
                        "Material de teste de composicao concorrente",
                        MaterialType.APOSTILA
                ));
            }

            courses.save(new Course(
                    courseId,
                    "Curso de teste de composicao concorrente",
                    List.of(codes.get(0))
            ));
        });

        original = courses.findById(courseId).orElseThrow();
    }

    @AfterEach
    void removeOnlyTestData() {
        if (courseId == null) return;

        assertTrue(workersStopped,
                "Threads ainda ativas; dados mantidos para diagnostico.");

        transaction().executeWithoutResult(status -> {
            jdbc.update(
                    "delete from course_materials where course_id = ?",
                    courseId
            );
            jdbc.update("delete from courses where id = ?", courseId);

            for (String code : codes) {
                jdbc.update("delete from materials where code = ?", code);
            }
        });
    }

    @Test
    void shouldAcceptOnlyOneConcurrentCompositionFromSameSnapshot()
            throws Exception {
        Course first = original.withComposition(
                List.of(codes.get(0), codes.get(1))
        );
        Course second = original.withComposition(
                List.of(codes.get(0), codes.get(2))
        );

        var start = new CyclicBarrier(2);
        var executor = Executors.newFixedThreadPool(2);
        workersStopped = false;

        try {
            var firstResult = executor.submit(
                    () -> attemptUpdate(first, start)
            );
            var secondResult = executor.submit(
                    () -> attemptUpdate(second, start)
            );

            boolean firstAccepted = firstResult.get(30, TimeUnit.SECONDS);
            boolean secondAccepted = secondResult.get(30, TimeUnit.SECONDS);

            assertNotEquals(firstAccepted, secondAccepted,
                    "Exatamente uma alteracao deve ser aceita.");

            Course stored = courses.findById(courseId).orElseThrow();
            Course winner = firstAccepted ? first : second;
            String rejectedCode = firstAccepted
                    ? codes.get(2)
                    : codes.get(1);

            assertEquals(courseId, stored.getId());
            assertEquals(original.getName(), stored.getName());
            assertTrue(stored.isActive());
            assertEquals(2, stored.getMaterialCodes().size());
            assertEquals(
                    new HashSet<>(winner.getMaterialCodes()),
                    new HashSet<>(stored.getMaterialCodes())
            );
            assertFalse(stored.getMaterialCodes().contains(rejectedCode),
                    "A composicao recusada nao deve ser mesclada com a vencedora.");

            assertEquals(
                    List.of(codes.get(0)),
                    original.getMaterialCodes(),
                    "O estado original deve permanecer inalterado."
            );
        } finally {
            executor.shutdownNow();
            workersStopped = executor.awaitTermination(30, TimeUnit.SECONDS);
            assertTrue(workersStopped, "As threads devem encerrar ao final.");
        }
    }

    private boolean attemptUpdate(
            Course updated,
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

            return courses.updateCompositionIfUnchanged(original, updated);
        }));
    }

    private TransactionTemplate transaction() {
        var template = new TransactionTemplate(transactionManager);
        template.setTimeout(25);
        return template;
    }
}
