package com.ojodchakra.agricultor.comunicado;

import com.ojodchakra.agricultor.parcela.Parcela;
import com.ojodchakra.agricultor.parcela.ParcelaRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class ComunicadoServicio {

    private static final double RADIO_TIERRA_KM = 6371.0;

    private final ComunicadoRepository comunicados;
    private final ParcelaRepository parcelas;

    public ComunicadoServicio(ComunicadoRepository comunicados, ParcelaRepository parcelas) {
        this.comunicados = comunicados;
        this.parcelas = parcelas;
    }

    /** Avisos activos que le corresponden a este agricultor, del más reciente al más antiguo. */
    public List<ComunicadoRespuesta> paraUsuario(String usuarioId) {
        List<Parcela> propias = parcelas.findAllByUsuarioIdOrderByNombreAsc(usuarioId);
        return comunicados.findAllByActivoTrueOrderByCreadoDesc().stream()
                .filter(comunicado -> llegaA(comunicado, propias))
                .map(ComunicadoRespuesta::desde)
                .toList();
    }

    /** Un aviso para todos llega a cualquiera. Uno de zona llega si alguna parcela está dentro del radio. */
    static boolean llegaA(Comunicado comunicado, List<Parcela> propias) {
        if ("TODOS".equals(comunicado.getAlcance())) {
            return true;
        }
        if (!"ZONA".equals(comunicado.getAlcance())
                || comunicado.getLatitud() == null
                || comunicado.getLongitud() == null
                || comunicado.getRadioKm() == null) {
            return false;
        }
        return propias.stream().anyMatch(parcela ->
                parcela.getLatitud() != null
                        && parcela.getLongitud() != null
                        && distanciaKm(comunicado.getLatitud(), comunicado.getLongitud(),
                        parcela.getLatitud(), parcela.getLongitud()) <= comunicado.getRadioKm());
    }

    /** Distancia en kilómetros entre dos puntos (fórmula del semiverseno). */
    static double distanciaKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RADIO_TIERRA_KM * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
