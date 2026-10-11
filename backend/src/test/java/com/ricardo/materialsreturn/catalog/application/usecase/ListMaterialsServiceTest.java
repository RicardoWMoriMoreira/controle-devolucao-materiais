package com.ricardo.materialsreturn.catalog.application.usecase;

import com.ricardo.materialsreturn.catalog.application.port.out.MaterialRepository;
import com.ricardo.materialsreturn.catalog.domain.Material;
import com.ricardo.materialsreturn.catalog.domain.MaterialType;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ListMaterialsServiceTest {

    @Test
    void shouldListAllWhenFilterIsAbsent() {
        var repository = mock(MaterialRepository.class);
        var expected = List.of(
                new Material("A", "Apostila", MaterialType.APOSTILA)
        );
        when(repository.findAll()).thenReturn(expected);

        assertEquals(expected, new ListMaterialsService(repository).list());

        verify(repository).findAll();
        verify(repository, never()).findByActive(anyBoolean());
    }

    @Test
    void shouldQueryActiveMaterials() {
        var repository = mock(MaterialRepository.class);
        var expected = List.of(
                new Material("A", "Apostila", MaterialType.APOSTILA)
        );
        when(repository.findByActive(true)).thenReturn(expected);

        assertEquals(expected, new ListMaterialsService(repository).list(true));

        verify(repository).findByActive(true);
        verify(repository, never()).findAll();
    }

    @Test
    void shouldQueryInactiveMaterials() {
        var repository = mock(MaterialRepository.class);
        var expected = List.of(
                new Material("A", "Apostila", MaterialType.APOSTILA).deactivate()
        );
        when(repository.findByActive(false)).thenReturn(expected);

        assertEquals(expected, new ListMaterialsService(repository).list(false));

        verify(repository).findByActive(false);
        verify(repository, never()).findAll();
    }
}
