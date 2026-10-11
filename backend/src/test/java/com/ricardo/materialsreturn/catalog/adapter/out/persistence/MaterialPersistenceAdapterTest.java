package com.ricardo.materialsreturn.catalog.adapter.out.persistence;

import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import jakarta.persistence.EntityManager;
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
class MaterialPersistenceAdapterTest {

    @Autowired
    private MaterialRepository materials;

    @Autowired
    private EntityManager entityManager;

    @Test
    void shouldPersistDeactivateAndFilterMaterial() {
        String code = "IT-" + UUID.randomUUID();
        materials.save(new Material(code, "Apostila de teste", MaterialType.APOSTILA));

        entityManager.clear();

        assertTrue(materials.findByCode(code).orElseThrow().isActive());
        assertTrue(materials.findByActive(true).stream()
                .anyMatch(material -> material.getCode().equals(code)));

        assertTrue(materials.deactivateIfActive(code));

        entityManager.clear();

        var restored = materials.findByCode(code).orElseThrow();

        assertFalse(restored.isActive());
        assertEquals("Apostila de teste", restored.getDescription());

        assertFalse(materials.findByActive(true).stream()
                .anyMatch(material -> material.getCode().equals(code)));
        assertTrue(materials.findByActive(false).stream()
                .anyMatch(material -> material.getCode().equals(code)));

        assertFalse(materials.deactivateIfActive(code));
    }

    @Test
    void shouldReactivatePreservingDataAndUpdatingFilters() {
        String code = "IT-" + UUID.randomUUID();
        materials.save(new Material(
                code, "Material para reativacao", MaterialType.KIT_ESTOJO
        ));

        assertTrue(materials.deactivateIfActive(code));
        entityManager.clear();
        assertFalse(materials.findByCode(code).orElseThrow().isActive());

        assertTrue(materials.reactivateIfInactive(code));
        entityManager.clear();

        var restored = materials.findByCode(code).orElseThrow();
        assertTrue(restored.isActive());
        assertEquals(code, restored.getCode());
        assertEquals("Material para reativacao", restored.getDescription());
        assertEquals(MaterialType.KIT_ESTOJO, restored.getType());

        assertTrue(materials.findByActive(true).stream()
                .anyMatch(material -> material.getCode().equals(code)));
        assertFalse(materials.findByActive(false).stream()
                .anyMatch(material -> material.getCode().equals(code)));

        assertFalse(materials.reactivateIfInactive(code));
    }

    @Test
    void shouldReturnFalseWhenReactivatingMissingMaterial() {
        assertFalse(materials.reactivateIfInactive("MISSING-" + UUID.randomUUID()));
    }

    @Test
    void shouldReturnFalseWhenDeactivatingMissingMaterial() {
        assertFalse(materials.deactivateIfActive("MISSING-" + UUID.randomUUID()));
    }
}
