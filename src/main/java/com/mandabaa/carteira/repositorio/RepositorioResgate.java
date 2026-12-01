package com.mandabaa.carteira.repositorio;

import com.mandabaa.carteira.entidade.Resgate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/** Acesso ao banco para resgates. */
public interface RepositorioResgate extends JpaRepository<Resgate, Long> {

    /** Histórico de resgates de um usuário, do mais recente para o mais antigo. */
    List<Resgate> findByUsuarioIdOrderByCriadoEmDesc(Long usuarioId);

    Optional<Resgate> findByIdAndOfertaId(Long id, Long ofertaId);

    List<Resgate> findByOfertaIdOrderByCriadoEmDesc(Long ofertaId);

    /** Busca resgate por código de comprovante único (para validação pelo parceiro). */
    Optional<Resgate> findByCodigoComprovante(String codigoComprovante);

    /** Lista solicitações por tipo e situação (ex.: CASHBACK em PAGAMENTO_PENDENTE). */
    List<Resgate> findByTipoAndSituacaoOrderByCriadoEmDesc(String tipo, String situacao);
}
