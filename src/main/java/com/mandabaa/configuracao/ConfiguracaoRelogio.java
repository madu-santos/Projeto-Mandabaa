package com.mandabaa.configuracao;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

/**
 * Relógio da aplicação no fuso da Paraíba.
 * Usado para saber se um ponto de coleta está aberto (US02). Nos testes ele é substituído por um relógio fixo.
 */
@Configuration
public class ConfiguracaoRelogio {

    @Bean
    public Clock relogio() {
        return Clock.system(ZoneId.of("America/Fortaleza"));
    }
}
