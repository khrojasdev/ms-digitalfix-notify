package cl.duoc.digitalfix.notify.config;

import cl.duoc.digitalfix.notify.mensajeria.MensajeInvalido;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.config.TopicConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.ExponentialBackOffWithMaxRetries;

/**
 * Kafka de notify, separado de la logica. El cliente (bootstrap, String
 * serializers y deserializers, consumer group) esta en application.yml bajo
 * spring.kafka. Aqui: el .DLT de las alertas y el manejo de errores.
 */
@Configuration
@ConditionalOnProperty(prefix = "digitalfix.kafka", name = "habilitado", havingValue = "true", matchIfMissing = true)
public class KafkaNotifyConfig {

    private static final Logger log = LoggerFactory.getLogger(KafkaNotifyConfig.class);

    @Bean
    public NewTopic topicoAlertasDlt(@Value("${digitalfix.kafka.topicos.alertas}") String alertas,
                                     @Value("${digitalfix.kafka.replicas:3}") int replicas) {
        return TopicBuilder.name(alertas + ".DLT")
                .partitions(3)
                .replicas(replicas)
                .config(TopicConfig.CLEANUP_POLICY_CONFIG, TopicConfig.CLEANUP_POLICY_DELETE)
                .config(TopicConfig.RETENTION_MS_CONFIG, String.valueOf(30L * 24 * 60 * 60 * 1000))
                .build();
    }

    /**
     * Reintentos con espera exponencial para fallas pasajeras; un mensaje
     * invalido va directo al .DLT (misma particion, con la excepcion en las
     * cabeceras).
     */
    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafka,
                                                 @Value("${digitalfix.kafka.reintentos.maximo:3}") int maximo,
                                                 @Value("${digitalfix.kafka.reintentos.espera-ms:1000}") long espera) {
        DeadLetterPublishingRecoverer haciaDlt = new DeadLetterPublishingRecoverer(kafka,
                (registro, error) -> new TopicPartition(registro.topic() + ".DLT", registro.partition()));
        ExponentialBackOffWithMaxRetries backoff = new ExponentialBackOffWithMaxRetries(maximo);
        backoff.setInitialInterval(espera);
        backoff.setMultiplier(2.0);

        DefaultErrorHandler manejador = new DefaultErrorHandler((registro, error) -> {
            log.error("[{}] particion {} offset {}: al .DLT ({})", registro.topic(), registro.partition(),
                    registro.offset(), error.getCause() == null ? error.getMessage() : error.getCause().getMessage());
            haciaDlt.accept(registro, error);
        }, backoff);
        manejador.addNotRetryableExceptions(MensajeInvalido.class);
        manejador.setRetryListeners((registro, error, intento) ->
                log.warn("[{}] offset {}: intento {} fallido", registro.topic(), registro.offset(), intento));
        return manejador;
    }
}
