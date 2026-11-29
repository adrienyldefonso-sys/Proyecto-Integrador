package com.ojodchakra.agricultor.comunicado;

import com.ojodchakra.agricultor.autenticacion.AuthServicio;
import com.ojodchakra.agricultor.error.NoAutorizadoException;
import com.ojodchakra.agricultor.error.SolicitudInvalidaException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/comunicados")
public class ComunicadoController {

    private final ComunicadoServicio servicio;
    private final AuthServicio autenticacion;

    public ComunicadoController(ComunicadoServicio servicio, AuthServicio autenticacion) {
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    /** La app pide los avisos que le corresponden; solo el dueño del token los recibe. */
    @GetMapping
    public List<ComunicadoRespuesta> listar(
            @RequestParam("usuarioId") String usuarioId,
            @RequestHeader(value = "Authorization", required = false) String autorizacion) {
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new SolicitudInvalidaException("Falta el usuario de la consulta.");
        }
        if (!autenticacion.esDelUsuario(autorizacion, usuarioId)) {
            throw new NoAutorizadoException("Tu sesión expiró. Vuelve a iniciar sesión.");
        }
        return servicio.paraUsuario(usuarioId);
    }
}
