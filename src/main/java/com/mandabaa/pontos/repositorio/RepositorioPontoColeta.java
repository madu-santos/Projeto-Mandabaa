package com.mandabaa.pontos.repositorio;

import com.mandabaa.pontos.entidade.PontoColeta;
import org.springframework.data.jpa.repository.JpaRepository;

/** Acesso ao banco para os pontos de coleta (US02). */
public interface RepositorioPontoColeta extends JpaRepository<PontoColeta, Long> {
}
