package br.com.elovital.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Liga o @Scheduled (usado pelo envio de lembretes por push). */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
