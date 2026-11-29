package cl.duoc.digitalfix.notify.mensajeria.sla;

import cl.duoc.digitalfix.notify.mensajeria.MensajeInvalido;
import cl.duoc.digitalfix.notify.service.AvisoSlaService;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertaSlaListenerTest {

    private final AvisoSlaService avisos = new AvisoSlaService();
    private final AlertaSlaListener listener =
            new AlertaSlaListener(avisos, new ObjectMapper().registerModule(new JavaTimeModule()));

    private static ConsumerRecord<String, String> registro(String valor) {
        return new ConsumerRecord<>("digitalfix.sla.alertas", 0, 0L, "9:SIN_ASIGNAR", valor);
    }

    @Test
    void leeLaAlertaComoLaPublicaReport() {
        listener.escuchar(registro("{\"version\":1,\"tipo\":\"SIN_ASIGNAR\",\"severidad\":\"MEDIA\",\"activa\":true,"
                + "\"ordenId\":9,\"empresaId\":7,\"estado\":\"CREADA\",\"minutosEnEstado\":31,\"limiteMinutos\":30,"
                + "\"mensaje\":\"La orden #9 lleva 31 min sin tecnico asignado.\","
                + "\"detectadaEn\":\"2026-11-27T13:00:00Z\",\"campoNuevo\":1}"));

        assertThat(avisos.recientes(7L)).singleElement()
                .satisfies(a -> assertThat(a.mensaje()).isEqualTo("[MEDIA] La orden #9 lleva 31 min sin tecnico asignado."));
    }

    @Test
    void unJsonRotoOIncompletoEsMensajeInvalido() {
        assertThatThrownBy(() -> listener.escuchar(registro("{roto"))).isInstanceOf(MensajeInvalido.class);
        assertThatThrownBy(() -> listener.escuchar(registro("{\"tipo\":\"SIN_ASIGNAR\"}")))
                .isInstanceOf(MensajeInvalido.class).hasMessageContaining("empresaId");
        assertThatThrownBy(() -> listener.escuchar(registro(null))).isInstanceOf(MensajeInvalido.class);
        assertThat(avisos.recientes(null)).isEmpty();
    }
}
