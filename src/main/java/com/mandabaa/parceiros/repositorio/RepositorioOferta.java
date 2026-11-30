package com.mandabaa.parceiros.repositorio;

import com.mandabaa.parceiros.entidade.Oferta;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/** Acesso ao banco para ofertas. */
public interface RepositorioOferta extends JpaRepository<Oferta, Long> {

    /** Ofertas ativas e com estoque disponível. */
    List<Oferta> findByAtivaTrueAndEstoqueGreaterThan(Integer estoqueMinimo);

    /** Todas as ofertas ativas ordenadas por custo em pontos (inclui esgotadas para exibir "Esgotado" na tela). */
    List<Oferta> findByAtivaTrueOrderByCustoPontosAsc();

    Optional<Oferta> findByIdAndEmpresaId(Long id, Long empresaId);

    List<Oferta> findByEmpresaIdOrderByIdDesc(Long empresaId);

    @Query("SELECT COUNT(r) FROM Resgate r WHERE r.oferta.id = :ofertaId")
    long contarResgates(@Param("ofertaId") Long ofertaId);

    @Query("SELECT COUNT(r) FROM Resgate r WHERE r.oferta.id = :ofertaId AND r.situacao = 'UTILIZADO'")
    long contarUtilizados(@Param("ofertaId") Long ofertaId);
}
