package cl.duoc.digitalfix.notify.mensajeria.sla;

import cl.duoc.digitalfix.notify.mensajeria.MensajeInvalido;
import cl.duoc.digitalfix.notify.service.AvisoSlaService;
import cl.duoc.digitalfix.notify.service.dto.AlertaSlaDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * Consumidor del topico digitalfix.sla.alertas, grupo notify-avisos-sla.
 *
 * Todas las instancias de notify comparten el grupo: cada alerta la procesa
 * una sola y el supervisor recibe un aviso, no uno por instancia.
 *
 * El valor llega como texto (StringDeserializer) y se convierte aqui; un JSON
 * roto o una alerta incompleta es MensajeInvalido y va al .DLT sin reintentar
 * (ver KafkaNotifyConfig). La logica esta en AvisoSlaService.
 */
@Component
@ConditionalOnProperty(prefix = "digitalfix.kafka", name = "habilitado", havingValue = "true", matchIfMissing = true)
public class AlertaSlaListener {

    private static final Logger log = LoggerFactory.getLogger(AlertaSlaListener.class);

    private final AvisoSlaService avisos;
    private final ObjectMapper json;

    public AlertaSlaListener(AvisoSlaService avisos, ObjectMapper json) {
        this.avisos = avisos;
        this.json = json;
    }

    @KafkaListener(id = "notify-alertas-sla",
            topics = "${digitalfix.kafka.topicos.alertas}",
            groupId = "${digitalfix.kafka.grupo}",
            concurrency = "${digitalfix.kafka.concurrencia}")
    public void escuchar(ConsumerRecord<String, String> registro) {
        log.debug("[{}] particion {} offset {} clave {}", registro.topic(), registro.partition(), registro.offset(),
                registro.key());
        avisos.registrar(leer(registro.value()));
    }

    AlertaSlaDto leer(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new MensajeInvalido("Alerta vacia.");
        }
        AlertaSlaDto alerta;
        try {
            alerta = json.readValue(valor, AlertaSlaDto.class);
        } catch (JsonProcessingException e) {
            throw new MensajeInvalido("La alerta no es un JSON valido: " + e.getOriginalMessage());
        }
        if (alerta.ordenId() == null || alerta.empresaId() == null || alerta.tipo() == null) {
            throw new MensajeInvalido("A la alerta le faltan ordenId, empresaId o tipo.");
        }
        return alerta;
    }
}
