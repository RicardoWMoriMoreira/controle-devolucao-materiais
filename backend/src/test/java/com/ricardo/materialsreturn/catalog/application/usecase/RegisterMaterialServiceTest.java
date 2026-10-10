package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import org.junit.jupiter.api.Test;
import com.ricardo.materialsreturn.catalog.application.exception.DuplicateMaterialCodeException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RegisterMaterialServiceTest {

    private final MaterialRepository repository =
            mock(MaterialRepository.class);

    private final RegisterMaterialService service =
            new RegisterMaterialService(repository);

    @Test
    void shouldSaveValidMaterial() {
        Material material = service.register(
                " PR.0354 ", "Apostila", MaterialType.APOSTILA
        );

        assertEquals("PR.0354", material.getCode());
        verify(repository).existsByCode("PR.0354");
        verify(repository).save(material);
    }

    @Test
    void shouldRejectDuplicateCodeWithoutSaving() {
        when(repository.existsByCode("PR.0354")).thenReturn(true);

        assertThrows(DuplicateMaterialCodeException.class, () ->
                service.register(
                        " PR.0354 ", "Apostila", MaterialType.APOSTILA
                )
        );

        verify(repository, never()).save(any(Material.class));
    }

    @Test
    void shouldRejectInvalidDataWithoutAccessingRepository() {
        assertThrows(IllegalArgumentException.class, () ->
                service.register(" ", "Apostila", MaterialType.APOSTILA)
        );

        verifyNoInteractions(repository);
    }
}

