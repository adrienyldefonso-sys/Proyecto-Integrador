package com.ojodchakra.agricultor.comunicado;

import java.time.Instant;
import java.time.ZoneOffset;

/** Lo que recibe la app. Django guarda las fechas en UTC, por eso se interpretan así. */
public record ComunicadoRespuesta(String id, String titulo, String mensaje, Instant creado) {

    public static ComunicadoRespuesta desde(Comunicado comunicado) {
        return new ComunicadoRespuesta(
                comunicado.getId(),
                comunicado.getTitulo(),
                comunicado.getMensaje(),
                comunicado.getCreado().toInstant(ZoneOffset.UTC));
    }
}
