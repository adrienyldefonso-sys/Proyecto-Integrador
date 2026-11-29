package com.ojodchakra.agricultor.comunicado;

import com.ojodchakra.agricultor.parcela.Parcela;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComunicadoServicioTest {

    private static final LocalDateTime AHORA = LocalDateTime.of(2026, 11, 29, 12, 0);

    private static Parcela parcela(double latitud, double longitud) {
        return new Parcela("p1", "u1", "Lote", "Papa", null, latitud, longitud, AHORA);
    }

    private static Comunicado zona(double latitud, double longitud, double radioKm) {
        return new Comunicado("c1", "Aviso", "Mensaje", "ZONA", latitud, longitud, radioKm, AHORA, true);
    }

    @Test
    void unAvisoParaTodosLlegaAunSinParcelas() {
        Comunicado todos = new Comunicado("c2", "Aviso", "Mensaje", "TODOS", null, null, null, AHORA, true);
        assertTrue(ComunicadoServicio.llegaA(todos, List.of()));
    }

    @Test
    void unAvisoDeZonaLlegaSiUnaParcelaEstaDentroDelRadio() {
        // Unos 330 metros de distancia con un radio de 1 km
        assertTrue(ComunicadoServicio.llegaA(zona(-12.0, -77.0, 1.0), List.of(parcela(-12.003, -77.0))));
    }

    @Test
    void unAvisoDeZonaNoLlegaAUnaParcelaLejana() {
        assertFalse(ComunicadoServicio.llegaA(zona(-12.0, -77.0, 1.0), List.of(parcela(-12.5, -77.5))));
    }

    @Test
    void unGradoDeLongitudEnElEcuadorSonUnos111Kilometros() {
        assertEquals(111.19, ComunicadoServicio.distanciaKm(0, 0, 0, 1), 0.5);
    }
}
