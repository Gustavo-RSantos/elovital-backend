package br.com.elovital.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Fuso do "dia" da pessoa idosa (padrão: horário de Brasília). Os instantes continuam em UTC no banco;
 * o fuso só define onde o dia começa e termina e a hora em que os lembretes disparam.
 * Troque com a propriedade elovital.fuso.
 */
@Component
public class AppClock {

    private final ZoneId zona;

    public AppClock(@Value("${elovital.fuso:America/Sao_Paulo}") String fuso) {
        this.zona = ZoneId.of(fuso);
    }

    public ZoneId zona() {
        return zona;
    }

    public LocalDate hoje() {
        return LocalDate.now(zona);
    }

    public Instant inicioDoDia(LocalDate dia) {
        return dia.atStartOfDay(zona).toInstant();
    }

    public Instant fimDoDia(LocalDate dia) {
        return dia.plusDays(1).atStartOfDay(zona).toInstant().minusMillis(1);
    }
}
