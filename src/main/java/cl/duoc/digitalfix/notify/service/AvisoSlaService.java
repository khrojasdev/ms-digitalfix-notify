package cl.duoc.digitalfix.notify.service;

import cl.duoc.digitalfix.notify.service.dto.AlertaSlaDto;
import cl.duoc.digitalfix.notify.web.dto.AvisoSlaDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Convierte una alerta de SLA (Kafka) en un aviso para el supervisor de la
 * empresa. No conoce Kafka: recibe el DTO ya leido.
 *
 * El "envio" queda en el log y en memoria para GET /api/avisos/sla, igual que
 * los demas avisos. Idempotente: una alerta repetida (Kafka entrega al menos
 * una vez) no se avisa dos veces.
 */
@Service
public class AvisoSlaService {

    private static final Logger log = LoggerFactory.getLogger(AvisoSlaService.class);
    private static final int MAX_AVISOS = 100;

    private final Deque<AvisoSlaDto> recientes = new ArrayDeque<>();
    private final Set<String> procesadas = ConcurrentHashMap.newKeySet();

    public synchronized Optional<AvisoSlaDto> registrar(AlertaSlaDto alerta) {
        String huella = alerta.ordenId() + ":" + alerta.tipo() + ":" + alerta.activa() + ":" + alerta.severidad()
                + ":" + alerta.detectadaEn();
        if (!procesadas.add(huella)) {
            log.info("Alerta {} ya avisada, se omite.", huella);
            return Optional.empty();
        }

        String mensaje = alerta.activa()
                ? "[" + alerta.severidad() + "] " + alerta.mensaje()
                : alerta.mensaje();
        AvisoSlaDto aviso = new AvisoSlaDto(alerta.ordenId(), alerta.tipo(), alerta.severidad(), alerta.activa(),
                mensaje, alerta.empresaId(), alerta.detectadaEn(), Instant.now());

        recientes.addFirst(aviso);
        while (recientes.size() > MAX_AVISOS) {
            recientes.removeLast();
        }
        if (alerta.activa()) {
            log.warn("Aviso SLA al supervisor [empresa {}]: {}", alerta.empresaId(), mensaje);
        } else {
            log.info("Aviso SLA al supervisor [empresa {}]: {}", alerta.empresaId(), mensaje);
        }
        return Optional.of(aviso);
    }

    /** Avisos de la empresa (o todos sin empresa), del mas nuevo al mas antiguo. */
    public synchronized List<AvisoSlaDto> recientes(Long empresaId) {
        List<AvisoSlaDto> lista = new ArrayList<>();
        for (AvisoSlaDto a : recientes) {
            if (empresaId == null || empresaId.equals(a.empresaId())) {
                lista.add(a);
            }
        }
        return lista;
    }
}
