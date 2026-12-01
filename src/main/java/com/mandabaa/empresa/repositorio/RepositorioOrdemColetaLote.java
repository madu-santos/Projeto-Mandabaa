package com.mandabaa.empresa.repositorio;

import com.mandabaa.empresa.entidade.OrdemColetaLote;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RepositorioOrdemColetaLote extends JpaRepository<OrdemColetaLote, Long> {
    List<OrdemColetaLote> findByEmpresaNomeOrderByDataSolicitacaoDesc(String empresaNome);
    List<OrdemColetaLote> findAllByOrderByDataSolicitacaoDesc();
}
