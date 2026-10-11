package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.exception.MaterialNotFoundException;
import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReactivateMaterialServiceTest {

    private final MaterialRepository materials = mock(MaterialRepository.class);
    private final ReactivateMaterialService service =
            new ReactivateMaterialService(materials);

    @Test
    void shouldReactivateInactiveMaterialUsingNormalizedCode() {
        var inactive = Material.restore(
                "TEST-01", "Apostila", MaterialType.APOSTILA, false
        );
        when(materials.findByCode("TEST-01")).thenReturn(Optional.of(inactive));
        when(materials.reactivateIfInactive("TEST-01")).thenReturn(true);

        assertDoesNotThrow(() -> service.reactivate(" TEST-01 "));

        verify(materials).findByCode("TEST-01");
        verify(materials).reactivateIfInactive("TEST-01");
        verify(materials, never()).save(any());
    }

    @Test
    void shouldRejectAlreadyActiveMaterial() {
        when(materials.findByCode("TEST-01")).thenReturn(Optional.of(
                new Material("TEST-01", "Apostila", MaterialType.APOSTILA)
        ));

        assertThrows(IllegalStateException.class,
                () -> service.reactivate("TEST-01"));

        verify(materials, never()).reactivateIfInactive(anyString());
    }

    @Test
    void shouldRejectMissingMaterial() {
        when(materials.findByCode("MISSING")).thenReturn(Optional.empty());

        assertThrows(MaterialNotFoundException.class,
                () -> service.reactivate("MISSING"));

        verify(materials, never()).reactivateIfInactive(anyString());
    }

    @Test
    void shouldRejectInvalidCodeBeforeAccessingRepository() {
        for (String code : new String[]{null, "", " ", "A".repeat(101)}) {
            assertThrows(IllegalArgumentException.class,
                    () -> service.reactivate(code));
        }

        verifyNoInteractions(materials);
    }

    @Test
    void shouldRejectConcurrentActivationChange() {
        when(materials.findByCode("TEST-01")).thenReturn(Optional.of(
                Material.restore("TEST-01", "Apostila", MaterialType.APOSTILA, false)
        ));
        when(materials.reactivateIfInactive("TEST-01")).thenReturn(false);

        assertThrows(IllegalStateException.class,
                () -> service.reactivate("TEST-01"));

        verify(materials, never()).save(any());
    }
}
