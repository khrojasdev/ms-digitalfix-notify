package cl.duoc.digitalfix.notify.web.dto;

import java.time.Instant;

/** Aviso al supervisor generado a partir de una alerta de SLA. */
public record AvisoSlaDto(
        Long ordenId,
        String tipo,
        String severidad,
        boolean activa,
        String mensaje,
        Long empresaId,
        Instant detectadaEn,
        Instant avisadoEn
) {
}
