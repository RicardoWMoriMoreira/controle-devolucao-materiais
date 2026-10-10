package com.ricardo.materialsreturn.catalog.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MaterialActivationTest {

    @Test
    void shouldCreateActiveMaterial() {
        var material = new Material("PR.0354", "Apostila", MaterialType.APOSTILA);

        assertTrue(material.isActive());
    }

    @Test
    void shouldDeactivateWithoutChangingOriginalOrMaterialData() {
        var original = new Material("PR.0354", "Apostila", MaterialType.APOSTILA);

        var inactive = original.deactivate();

        assertTrue(original.isActive());
        assertFalse(inactive.isActive());
        assertEquals(original.getCode(), inactive.getCode());
        assertEquals(original.getDescription(), inactive.getDescription());
        assertEquals(original.getType(), inactive.getType());
    }

    @Test
    void shouldRestoreSavedActivationState() {
        var active = Material.restore(
                "PR.0354", "Apostila", MaterialType.APOSTILA, true
        );
        var inactive = Material.restore(
                "PR.0354", "Apostila", MaterialType.APOSTILA, false
        );

        assertTrue(active.isActive());
        assertFalse(inactive.isActive());
    }

    @Test
    void shouldKeepInactiveMaterialInactiveWhenDeactivatedAgain() {
        var inactive = new Material(
                "PR.0354", "Apostila", MaterialType.APOSTILA
        ).deactivate();

        assertFalse(inactive.deactivate().isActive());
    }
}
