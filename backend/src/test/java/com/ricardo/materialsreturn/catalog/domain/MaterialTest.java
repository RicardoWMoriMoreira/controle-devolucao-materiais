package com.ricardo.materialsreturn.catalog.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MaterialTest {

    @Test
    void shouldCreateValidMaterial() {
        Material material = new Material(
                " PR.0354 ",
                " Apostila de combate a incendio ",
                MaterialType.APOSTILA
        );

        assertEquals("PR.0354", material.getCode());
        assertEquals(
                "Apostila de combate a incendio",
                material.getDescription()
        );
        assertEquals(MaterialType.APOSTILA, material.getType());
    }

    @Test
    void shouldRejectMissingCode() {
        for (String code : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Material(code, "Apostila", MaterialType.APOSTILA)
            );
        }
    }

    @Test
    void shouldRejectMissingDescription() {
        for (String description : new String[]{null, "", "   "}) {
            assertThrows(IllegalArgumentException.class, () ->
                    new Material("PR.0354", description, MaterialType.APOSTILA)
            );
        }
    }

    @Test
    void shouldRejectMissingType() {
        assertThrows(IllegalArgumentException.class, () ->
                new Material("PR.0354", "Apostila", null)
        );
    }

    @Test
    void shouldAcceptCodeWith100Characters() {
        Material material = new Material(
                "A".repeat(100), "Apostila", MaterialType.APOSTILA
        );

        assertEquals(100, material.getCode().length());
    }

    @Test
    void shouldRejectCodeWith101Characters() {
        assertThrows(IllegalArgumentException.class, () ->
                new Material(
                        "A".repeat(101), "Apostila", MaterialType.APOSTILA
                )
        );
    }
}
