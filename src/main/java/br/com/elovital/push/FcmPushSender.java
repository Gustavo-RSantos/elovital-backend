package br.com.elovital.push;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.messaging.AndroidConfig;
import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.FirebaseMessagingException;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.MessagingErrorCode;
import com.google.firebase.messaging.Notification;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

/**
 * Envio real pelo Firebase Admin SDK. Só é criado com elovital.push.enabled=true.
 *
 * ATENÇÃO: o app mobile pode registrar um Firebase Installation ID (FID) em vez de um token FCM clássico.
 * Se o Firebase recusar o FID no campo "token" (INVALID_ARGUMENT / UNREGISTERED nos logs), o app deve
 * ser configurado para o modo de token clássico. Veja o README do patch.
 */
@Component
@ConditionalOnProperty(name = "elovital.push.enabled", havingValue = "true")
public class FcmPushSender implements PushSender {

    private static final Logger log = LoggerFactory.getLogger(FcmPushSender.class);

    private final FirebaseMessaging messaging;

    public FcmPushSender(@Value("${elovital.push.credenciais:}") String credenciais) throws IOException {
        if (credenciais == null || credenciais.isBlank()) {
            throw new IllegalStateException(
                    "Defina elovital.push.credenciais (caminho do JSON da conta de serviço do Firebase).");
        }
        FirebaseApp app;
        if (FirebaseApp.getApps().isEmpty()) {
            try (InputStream in = new FileInputStream(credenciais)) {
                app = FirebaseApp.initializeApp(FirebaseOptions.builder()
                        .setCredentials(GoogleCredentials.fromStream(in))
                        .build());
            }
        } else {
            app = FirebaseApp.getInstance();
        }
        this.messaging = FirebaseMessaging.getInstance(app);
    }

    @Override
    public Resultado enviar(String token, String titulo, String corpo, Map<String, String> dados) {
        Message mensagem = Message.builder()
                .setToken(token)
                .setNotification(Notification.builder().setTitle(titulo).setBody(corpo).build())
                .putAllData(dados)
                .setAndroidConfig(AndroidConfig.builder().setPriority(AndroidConfig.Priority.HIGH).build())
                .build();
        try {
            messaging.send(mensagem);
            return Resultado.ENVIADO;
        } catch (FirebaseMessagingException e) {
            if (e.getMessagingErrorCode() == MessagingErrorCode.UNREGISTERED) {
                return Resultado.TOKEN_INVALIDO;
            }
            log.warn("Falha ao enviar push ({}): {}", e.getMessagingErrorCode(), e.getMessage());
            return Resultado.FALHA;
        }
    }
}
