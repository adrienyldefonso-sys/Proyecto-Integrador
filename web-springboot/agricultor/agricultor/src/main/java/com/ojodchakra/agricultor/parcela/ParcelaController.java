package com.ojodchakra.agricultor.parcela;

import com.ojodchakra.agricultor.autenticacion.AuthServicio;
import com.ojodchakra.agricultor.error.NoAutorizadoException;
import com.ojodchakra.agricultor.error.SolicitudInvalidaException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/parcelas")
public class ParcelaController {

    private final ParcelaRepository repositorio;
    private final ParcelaServicio servicio;
    private final AuthServicio autenticacion;

    public ParcelaController(ParcelaRepository repositorio, ParcelaServicio servicio,
                             AuthServicio autenticacion) {
        this.repositorio = repositorio;
        this.servicio = servicio;
        this.autenticacion = autenticacion;
    }

    /** Solo devuelve las parcelas del dueño del token. */
    @GetMapping
    public List<ParcelaRespuesta> listar(
            @RequestParam("usuarioId") String usuarioId,
            @RequestHeader(value = "Authorization", required = false) String autorizacion) {
        if (usuarioId == null || usuarioId.isBlank()) {
            throw new SolicitudInvalidaException("Falta el usuario de la consulta.");
        }
        if (!autenticacion.esDelUsuario(autorizacion, usuarioId)) {
            throw new NoAutorizadoException("Tu sesión expiró. Vuelve a iniciar sesión.");
        }
        return repositorio.findAllByUsuarioIdOrderByNombreAsc(usuarioId).stream()
                .map(ParcelaRespuesta::desde)
                .toList();
    }

    /** Una parcela ajena responde 404, igual que una inexistente: no revela que exista. */
    @GetMapping("/{id}")
    public ParcelaRespuesta obtener(
            @PathVariable String id,
            @RequestHeader(value = "Authorization", required = false) String autorizacion) {
        return repositorio.findById(id)
                .filter(parcela -> autenticacion.esDelUsuario(autorizacion, parcela.getUsuarioId()))
                .map(ParcelaRespuesta::desde)
                .orElseThrow(() -> new ParcelaNoEncontradaException(id));
    }

    @PostMapping
    public ResponseEntity<ParcelaRespuesta> registrar(
            @Valid @RequestBody ParcelaSolicitud solicitud, HttpServletRequest request) {
        ParcelaServicio.Resultado resultado = servicio.registrar(solicitud, request.getRemoteAddr());
        HttpStatus estado = resultado.creada() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(estado).body(ParcelaRespuesta.desde(resultado.parcela()));
    }
}