package cl.duoc.digitalfix.notify;

import cl.duoc.digitalfix.notify.service.AvisoSlaService;
import cl.duoc.digitalfix.notify.service.dto.AlertaSlaDto;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class AvisoSlaServiceTest {

    private static final Instant EN = Instant.parse("2026-11-27T13:00:00Z");

    private static AlertaSlaDto alerta(long orden, long empresa, boolean activa, String severidad) {
        return new AlertaSlaDto(1, "SIN_TECNICO", severidad, activa, orden, empresa, "POR_REASIGNAR", 0, 0, "Ana",
                activa ? "La orden #" + orden + " quedo sin tecnico." : "Resuelta: la orden #" + orden + " ya no esta POR_REASIGNAR.",
                EN);
    }

    @Test
    void avisaAlSupervisorConLaSeveridadYTambienCuandoSeResuelve() {
        AvisoSlaService service = new AvisoSlaService();

        assertThat(service.registrar(alerta(1, 7, true, "ALTA"))).get()
                .satisfies(a -> assertThat(a.mensaje()).isEqualTo("[ALTA] La orden #1 quedo sin tecnico."));
        assertThat(service.registrar(alerta(1, 7, false, "ALTA"))).isPresent();

        assertThat(service.recientes(7L)).hasSize(2);
        assertThat(service.recientes(7L).get(0).activa()).isFalse();
    }

    @Test
    void unaAlertaRepetidaNoSeAvisaDosVecesYCadaEmpresaVeLasSuyas() {
        AvisoSlaService service = new AvisoSlaService();
        service.registrar(alerta(2, 7, true, "MEDIA"));
        assertThat(service.registrar(alerta(2, 7, true, "MEDIA"))).isEmpty();
        service.registrar(alerta(3, 8, true, "MEDIA"));

        assertThat(service.recientes(7L)).hasSize(1);
        assertThat(service.recientes(8L)).hasSize(1);
        assertThat(service.recientes(null)).hasSize(2);
    }
}
