package com.mandabaa.pontos.servico;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.entidade.PontoColeta;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Transforma um ponto de coleta no que o usuário pode ver (US02):
 * informação ausente ou desatualizada nunca é apresentada como confirmada.
 */
final class ConversorPontoColeta {

    static final String INDISPONIVEL = "Indisponível";
    private static final String STATUS_INDISPONIVEL = "INDISPONIVEL";
    private static final int DIAS_DE_VALIDADE_DOS_DADOS = 90;
    private static final String ENDERECO_ROTA = "https://www.google.com/maps/dir/?api=1&destination=";
    private static final Map<DayOfWeek, String> NOMES_DOS_DIAS = Map.of(
            DayOfWeek.MONDAY, "Seg", DayOfWeek.TUESDAY, "Ter", DayOfWeek.WEDNESDAY, "Qua",
            DayOfWeek.THURSDAY, "Qui", DayOfWeek.FRIDAY, "Sex", DayOfWeek.SATURDAY, "Sáb",
            DayOfWeek.SUNDAY, "Dom");

    private static final String SIGNIFICADO_VERIFICADO_ATIVO =
            "Ponto com vistoria presencial ativa. Horários, pesagem e materiais aceitos foram confirmados pela equipe.";
    private static final String SIGNIFICADO_VERIFICADO_DESATUALIZADO =
            "Ponto com vistoria presencial realizada anteriormente, porém com dados cadastrais sem atualização há mais de 90 dias.";
    private static final String SIGNIFICADO_NAO_VERIFICADO =
            "Ponto cadastrado pela comunidade ou parceiro, sem auditoria presencial confirmada pela equipe.";

    private ConversorPontoColeta() {
    }

    static PontoColetaDTO converter(PontoColeta ponto, LocalDateTime agora) {
        boolean desatualizado = estaDesatualizado(ponto, agora.toLocalDate());
        boolean horarioConfiavel = !desatualizado && temHorario(ponto);

        return PontoColetaDTO.builder()
                .id(ponto.getId())
                .nome(ponto.getNome())
                .endereco(ponto.getEndereco())
                .bairro(ponto.getBairro())
                .cidade(ponto.getCidade())
                .cep(ponto.getCep())
                .horarioFuncionamento(horarioConfiavel ? descreverHorario(ponto) : INDISPONIVEL)
                .statusFuncionamento(horarioConfiavel ? calcularStatus(ponto, agora) : STATUS_INDISPONIVEL)
                .condicoesRecebimento(desatualizado ? INDISPONIVEL : textoOuIndisponivel(ponto.getCondicoesRecebimento()))
                .limiteEntrega(desatualizado ? INDISPONIVEL : descreverLimite(ponto.getLimiteEntregaKg()))
                .verificado(temRegistroDeVerificacao(ponto))
                .dataVerificacao(ponto.getDataVerificacao())
                .origemDados(textoOuIndisponivel(ponto.getOrigemDados()))
                .dataAtualizacao(ponto.getDataAtualizacao())
                .dadosDesatualizados(desatualizado)
                .itensVerificados(desatualizado ? INDISPONIVEL : textoOuIndisponivel(ponto.getItensVerificados()))
                .responsavelVerificacao(textoOuIndisponivel(ponto.getResponsavelVerificacao()))
                .canalContato(textoOuIndisponivel(ponto.getCanalContato()))
                .significadoVerificacao(descreverSignificadoVerificacao(temRegistroDeVerificacao(ponto), desatualizado))
                .linkRota(montarLinkDeRota(ponto))
                .build();
    }

    private static String descreverSignificadoVerificacao(boolean verificado, boolean desatualizado) {
        if (!verificado) {
            return SIGNIFICADO_NAO_VERIFICADO;
        }
        if (desatualizado) {
            return SIGNIFICADO_VERIFICADO_DESATUALIZADO;
        }
        return SIGNIFICADO_VERIFICADO_ATIVO;
    }

    private static boolean estaDesatualizado(PontoColeta ponto, LocalDate hoje) {
        LocalDate atualizacao = ponto.getDataAtualizacao();
        return atualizacao == null || atualizacao.isBefore(hoje.minusDays(DIAS_DE_VALIDADE_DOS_DADOS));
    }

    private static boolean temHorario(PontoColeta ponto) {
        return !diasDeFuncionamento(ponto).isEmpty()
                && ponto.getHorarioAbertura() != null && ponto.getHorarioFechamento() != null;
    }

    /**
     * Dias cadastrados no ponto. Se estiverem vazios ou com algum valor inválido, devolve lista vazia:
     * o horário vira "Indisponível" e o erro de um cadastro não derruba a busca inteira.
     */
    private static List<DayOfWeek> diasDeFuncionamento(PontoColeta ponto) {
        if (ponto.getDiasFuncionamento() == null || ponto.getDiasFuncionamento().isBlank()) {
            return List.of();
        }
        try {
            return Arrays.stream(ponto.getDiasFuncionamento().split(","))
                    .map(dia -> DayOfWeek.valueOf(dia.trim()))
                    .toList();
        } catch (IllegalArgumentException cadastroInvalido) {
            return List.of();
        }
    }

    private static String descreverHorario(PontoColeta ponto) {
        String dias = diasDeFuncionamento(ponto).stream()
                .map(NOMES_DOS_DIAS::get)
                .collect(Collectors.joining(", "));
        return dias + " • " + ponto.getHorarioAbertura() + " às " + ponto.getHorarioFechamento();
    }

    private static String calcularStatus(PontoColeta ponto, LocalDateTime agora) {
        LocalTime hora = agora.toLocalTime();
        boolean aberto = diasDeFuncionamento(ponto).contains(agora.getDayOfWeek())
                && !hora.isBefore(ponto.getHorarioAbertura())
                && hora.isBefore(ponto.getHorarioFechamento());
        return aberto ? "ABERTO" : "FECHADO";
    }

    private static String descreverLimite(Double limiteKg) {
        if (limiteKg == null) {
            return INDISPONIVEL;
        }
        String numero = limiteKg % 1 == 0 ? String.valueOf(limiteKg.longValue()) : limiteKg.toString().replace('.', ',');
        return "Até " + numero + " kg por entrega";
    }

    private static boolean temRegistroDeVerificacao(PontoColeta ponto) {
        return Boolean.TRUE.equals(ponto.getVerificado()) && ponto.getDataVerificacao() != null;
    }

    private static String textoOuIndisponivel(String texto) {
        return texto == null || texto.isBlank() ? INDISPONIVEL : texto;
    }

    private static String montarLinkDeRota(PontoColeta ponto) {
        boolean temCoordenadas = ponto.getLatitude() != null && ponto.getLongitude() != null;
        String destino = temCoordenadas
                ? ponto.getLatitude() + "," + ponto.getLongitude()
                : URLEncoder.encode(ponto.getEndereco() + ", " + ponto.getCidade(), StandardCharsets.UTF_8);
        return ENDERECO_ROTA + destino;
    }
}
