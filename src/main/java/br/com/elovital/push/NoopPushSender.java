package br.com.elovital.push;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Map;

/** Padrão em desenvolvimento: não envia nada, só registra em log o que seria enviado. */
@Component
@ConditionalOnProperty(name = "elovital.push.enabled", havingValue = "false", matchIfMissing = true)
public class NoopPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(NoopPushSender.class);

    @Override
    public Resultado enviar(String token, String titulo, String corpo, Map<String, String> dados) {
        log.info("[push desligado] '{}' - '{}' {}", titulo, corpo, dados);
        return Resultado.ENVIADO;
    }
}
