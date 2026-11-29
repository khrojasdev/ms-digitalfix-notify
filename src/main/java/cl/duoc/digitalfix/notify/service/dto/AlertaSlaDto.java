package cl.duoc.digitalfix.notify.service.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;

/**
 * Alerta de SLA tal como la publica ms-digitalfix-report en el topico Kafka
 * digitalfix.sla.alertas. notify lee solo lo que necesita para avisar.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record AlertaSlaDto(
        int version,
        String tipo,              // SIN_ASIGNAR, SIN_TECNICO, DESPLAZAMIENTO_EXCEDIDO, EJECUCION_EXCEDIDA
        String severidad,         // MEDIA o ALTA
        boolean activa,           // false: la alerta se resolvio
        Long ordenId,
        Long empresaId,
        String estado,
        long minutosEnEstado,
        int limiteMinutos,
        String tecnicoNombre,
        String mensaje,
        Instant detectadaEn
) {
}
