package br.com.elovital.push;

import java.util.Map;

public interface PushSender {

    enum Resultado { ENVIADO, TOKEN_INVALIDO, FALHA }

    Resultado enviar(String token, String titulo, String corpo, Map<String, String> dados);
}
