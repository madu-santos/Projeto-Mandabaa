package com.mandabaa.empresa.entidade;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

@Entity
@Table(name = "ordem_coleta_lote")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrdemColetaLote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Dona do lote. O nome é apenas informativo. */
    @Column(name = "empresa_id")
    private Long empresaId;

    @Column(name = "empresa_nome", nullable = false)
    private String empresaNome;

    @Column(name = "ponto_coleta", nullable = false)
    private String pontoColeta;

    @Column(name = "peso_kg", nullable = false)
    private Double pesoKg;

    @Column(name = "data_solicitacao", nullable = false)
    private LocalDate dataSolicitacao;

    @Column(name = "data_prevista")
    private LocalDate dataPrevista;

    private String transportadora;

    @Column(nullable = false)
    private String status; // SOLICITADO, EM_TRANSITO, CONCLUIDO
}
