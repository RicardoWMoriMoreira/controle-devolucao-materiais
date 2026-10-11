package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.CourseRepository;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Course;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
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
class CoursePersistenceAdapterTest {

    @Test
    void shouldReactivatePreservingCourseData() {
        String code = "IT-" + UUID.randomUUID();
        UUID id = UUID.randomUUID();

        materials.save(new Material(code, "Apostila", MaterialType.APOSTILA));
        courses.save(new Course(id, "Curso para reativacao", List.of(code)));
        entityManager.clear();

        assertTrue(courses.deactivateIfActive(id));
        entityManager.clear();

        assertFalse(courses.findById(id).orElseThrow().isActive());

        assertTrue(courses.reactivateIfInactive(id));
        entityManager.clear();

        var restored = courses.findById(id).orElseThrow();
        assertEquals(id, restored.getId());
        assertEquals("Curso para reativacao", restored.getName());
        assertEquals(List.of(code), restored.getMaterialCodes());
        assertTrue(restored.isActive());

        assertTrue(courses.findByActive(true).stream()
                .anyMatch(course -> course.getId().equals(id)));
        assertFalse(courses.findByActive(false).stream()
                .anyMatch(course -> course.getId().equals(id)));

        assertFalse(courses.reactivateIfInactive(id));
    }

    @Test
    void shouldReturnFalseWhenReactivatingMissingCourse() {
        assertFalse(courses.reactivateIfInactive(UUID.randomUUID()));
    }

    @Autowired
    private CourseRepository courses;

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistDeactivateAndFilterCourse() {
        String code = "IT-" + UUID.randomUUID();
        UUID id = UUID.randomUUID();

        materials.save(new Material(code, "Apostila", MaterialType.APOSTILA));
        courses.save(new Course(id, "Curso de teste", List.of(code)));

        entityManager.clear();

        var original = courses.findById(id).orElseThrow();
        assertTrue(original.isActive());
        assertEquals(List.of(code), original.getMaterialCodes());

        assertTrue(courses.deactivateIfActive(id));
        entityManager.clear();

        var inactive = courses.findById(id).orElseThrow();
        assertFalse(inactive.isActive());
        assertEquals(List.of(code), inactive.getMaterialCodes());

        assertFalse(courses.findByActive(true).stream()
                .anyMatch(course -> course.getId().equals(id)));
        assertTrue(courses.findByActive(false).stream()
                .anyMatch(course -> course.getId().equals(id)));

        assertFalse(courses.deactivateIfActive(id));
    }

    @Test
    void shouldRejectCompositionUpdateWhenActivationStateChanged() {
        String code = "IT-" + UUID.randomUUID();
        UUID id = UUID.randomUUID();

        materials.save(new Material(code, "Apostila", MaterialType.APOSTILA));
        courses.save(new Course(id, "Curso de teste", List.of(code)));
        entityManager.clear();

        var original = courses.findById(id).orElseThrow();
        var updated = original.withComposition(List.of());

        assertTrue(courses.deactivateIfActive(id));
        entityManager.clear();

        assertFalse(courses.updateCompositionIfUnchanged(original, updated));

        entityManager.clear();
        var restored = courses.findById(id).orElseThrow();
        assertFalse(restored.isActive());
        assertEquals(List.of(code), restored.getMaterialCodes());
    }

    @Test
    void shouldUpdateCompositionAndPreserveActiveState() {
        String firstCode = "IT-" + UUID.randomUUID();
        String secondCode = "IT-" + UUID.randomUUID();
        UUID id = UUID.randomUUID();

        materials.save(new Material(firstCode, "Apostila A", MaterialType.APOSTILA));
        materials.save(new Material(secondCode, "Apostila B", MaterialType.APOSTILA));
        courses.save(new Course(id, "Curso de teste", List.of(firstCode)));
        entityManager.clear();

        var original = courses.findById(id).orElseThrow();
        var updated = original.withComposition(List.of(secondCode));

        assertTrue(courses.updateCompositionIfUnchanged(original, updated));
        entityManager.clear();

        var restored = courses.findById(id).orElseThrow();
        assertTrue(restored.isActive());
        assertEquals(List.of(secondCode), restored.getMaterialCodes());
    }
}
