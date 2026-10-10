package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.MaterialNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeactivateMaterialServiceTest {

    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final DeactivateMaterialService service =
            new DeactivateMaterialService(materials);

    private Material activeMaterial() {
        return new Material("PR.0354", "Apostila", MaterialType.APOSTILA);
    }

    @Test
    void shouldDeactivateMaterialUsingNormalizedCode() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(activeMaterial()));
        when(materials.deactivateIfActive("PR.0354")).thenReturn(true);

        var result = service.deactivate(" PR.0354 ");

        assertFalse(result.isActive());
        assertEquals("PR.0354", result.getCode());
        verify(materials).deactivateIfActive("PR.0354");
    }

    @Test
    void shouldRejectMissingMaterial() {
        when(materials.findByCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(MaterialNotFoundException.class,
                () -> service.deactivate("UNKNOWN"));

        verify(materials, never()).deactivateIfActive(anyString());
    }

    @Test
    void shouldRejectAlreadyInactiveMaterial() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(activeMaterial().deactivate()));

        assertThrows(IllegalStateException.class,
                () -> service.deactivate("PR.0354"));

        verify(materials, never()).deactivateIfActive(anyString());
    }

    @Test
    void shouldRejectWhenConditionalUpdateFails() {
        when(materials.findByCode("PR.0354"))
                .thenReturn(Optional.of(activeMaterial()));
        when(materials.deactivateIfActive("PR.0354")).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> service.deactivate("PR.0354"));
    }

    @Test
    void shouldRejectInvalidCodeBeforeAccessingRepository() {
        for (String code : new String[]{null, " ", "a".repeat(101)}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.deactivate(code));
        }

        verifyNoInteractions(materials);
    }
}
