package org.handel.incheki.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SucursalTest {
    @Test
    void creaSucursalActivaConNombre() {
        Sucursal sucursal = Sucursal.builder()
                .nombre("Sucursal principal")
                .build();

        assertEquals("Sucursal principal", sucursal.getNombre());
        assertTrue(sucursal.isActiva());
    }

    @Test
    void permiteDesactivarSucursal() {
        Sucursal sucursal = Sucursal.builder()
                .nombre("Sucursal principal")
                .activa(false)
                .build();

        assertFalse(sucursal.isActiva());
    }
}
