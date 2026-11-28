package com.mandabaa.pontos.entidade;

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
import java.time.LocalTime;

/**
 * Ponto de coleta de PET (US02).
 * Os campos de verificação também atendem à US08 (consulta da verificação).
 * Campos opcionais ficam nulos quando a informação não existe: a tela mostra "Indisponível".
 */
@Entity
@Table(name = "ponto_coleta")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PontoColeta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false)
    private String endereco;

    private String bairro;

    @Column(nullable = false)
    private String cidade;

    private String cep;

    private Double latitude;

    private Double longitude;

    /** Dias no formato de java.time.DayOfWeek, separados por vírgula (ex.: "MONDAY,TUESDAY"). */
    @Column(name = "dias_funcionamento")
    private String diasFuncionamento;

    @Column(name = "horario_abertura")
    private LocalTime horarioAbertura;

    @Column(name = "horario_fechamento")
    private LocalTime horarioFechamento;

    @Column(name = "condicoes_recebimento")
    private String condicoesRecebimento;

    /** Limite por entrega em kg, quando aplicável. */
    @Column(name = "limite_entrega_kg")
    private Double limiteEntregaKg;

    @Column(nullable = false)
    @Builder.Default
    private Boolean verificado = false;

    @Column(name = "data_verificacao")
    private LocalDate dataVerificacao;

    @Column(name = "origem_dados")
    private String origemDados;

    @Column(name = "data_atualizacao")
    private LocalDate dataAtualizacao;
}
