package com.mandabaa.pontos.servico;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Busca de pontos de coleta (US02). */
@Service
@RequiredArgsConstructor
public class ServicoBuscaPontos {

    private final RepositorioPontoColeta repositorioPontoColeta;
    private final Clock relogio;

    public List<PontoColetaDTO> buscarProximos(Double latitude, Double longitude) {
        if (latitude == null || longitude == null || latitude < -90 || latitude > 90
                || longitude < -180 || longitude > 180) {
            throw new IllegalArgumentException("Localização inválida.");
        }
        List<PontoColetaDTO> resultado = new ArrayList<>();
        for (PontoColeta p : repositorioPontoColeta.findAll()) {
            if (p.getLatitude() == null || p.getLongitude() == null) {
                continue;
            }
            double dLat = Math.toRadians(p.getLatitude() - latitude);
            double dLon = Math.toRadians(p.getLongitude() - longitude);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(p.getLatitude()))
                    * Math.sin(dLon / 2) * Math.sin(dLon / 2);
            double km = 6371 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
            if (km <= 10) {
                PontoColetaDTO dto = converter(p);
                dto.setDistanciaKm(Math.round(km * 10) / 10.0);
                resultado.add(dto);
            }
        }
        resultado.sort((x, y) -> Double.compare(x.getDistanciaKm(), y.getDistanciaKm()));
        return resultado;
    }

    public List<PontoColetaDTO> buscarPorLocalidade(String termo) {
        if (termo == null || termo.trim().length() < 2) {
            throw new IllegalArgumentException("Informe um bairro, cidade ou CEP com pelo menos 2 caracteres.");
        }
        String busca = semAcento(termo.trim());
        String digitos = termo.replaceAll("[^0-9]", "");
        boolean ehCep = termo.trim().matches("[0-9\\- .]+") && digitos.length() >= 5;
        List<PontoColetaDTO> resultado = new ArrayList<>();
        for (PontoColeta p : repositorioPontoColeta.findAll()) {
            boolean confere = ehCep
                    ? p.getCep() != null && p.getCep().replaceAll("[^0-9]", "").startsWith(digitos)
                    : semAcento(p.getBairro()).contains(busca) || semAcento(p.getCidade()).contains(busca);
            if (confere) {
                resultado.add(converter(p));
            }
        }
        return resultado;
    }

    private String semAcento(String texto) {
        if (texto == null) {
            return "";
        }
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
    }

    private PontoColetaDTO converter(PontoColeta p) {
        LocalDate hoje = LocalDate.now(relogio);
        boolean desatualizado = p.getDataAtualizacao() == null || p.getDataAtualizacao().isBefore(hoje.minusDays(90));
        boolean temHorario = !desatualizado && p.getDiasFuncionamento() != null && !p.getDiasFuncionamento().isBlank()
                && p.getHorarioAbertura() != null && p.getHorarioFechamento() != null;

        String horario = "Indisponível";
        String status = "INDISPONIVEL";
        if (temHorario) {
            List<String> dias = new ArrayList<>();
            for (String d : p.getDiasFuncionamento().split(",")) {
                dias.add(switch (DayOfWeek.valueOf(d.trim())) {
                    case MONDAY -> "Seg";
                    case TUESDAY -> "Ter";
                    case WEDNESDAY -> "Qua";
                    case THURSDAY -> "Qui";
                    case FRIDAY -> "Sex";
                    case SATURDAY -> "Sáb";
                    case SUNDAY -> "Dom";
                });
            }
            horario = String.join(", ", dias) + " • " + p.getHorarioAbertura() + " às " + p.getHorarioFechamento();

            LocalDateTime agora = LocalDateTime.now(relogio);
            LocalTime hora = agora.toLocalTime();
            boolean aberto = p.getDiasFuncionamento().contains(agora.getDayOfWeek().name())
                    && !hora.isBefore(p.getHorarioAbertura()) && hora.isBefore(p.getHorarioFechamento());
            status = aberto ? "ABERTO" : "FECHADO";
        }

        String condicoes = desatualizado || p.getCondicoesRecebimento() == null || p.getCondicoesRecebimento().isBlank()
                ? "Indisponível" : p.getCondicoesRecebimento();

        String limite = desatualizado || p.getLimiteEntregaKg() == null
                ? "Indisponível"
                : "Até " + p.getLimiteEntregaKg().toString().replace(".0", "").replace('.', ',') + " kg por entrega";

        String destino = p.getLatitude() != null && p.getLongitude() != null
                ? p.getLatitude() + "," + p.getLongitude()
                : URLEncoder.encode(p.getEndereco() + ", " + p.getCidade(), StandardCharsets.UTF_8);

        return PontoColetaDTO.builder()
                .id(p.getId())
                .nome(p.getNome())
                .endereco(p.getEndereco())
                .bairro(p.getBairro())
                .cidade(p.getCidade())
                .cep(p.getCep())
                .horarioFuncionamento(horario)
                .condicoesRecebimento(condicoes)
                .limiteEntrega(limite)
                .statusFuncionamento(status)
                .verificado(Boolean.TRUE.equals(p.getVerificado()) && p.getDataVerificacao() != null)
                .dataVerificacao(p.getDataVerificacao())
                .origemDados(p.getOrigemDados() == null || p.getOrigemDados().isBlank()
                        ? "Indisponível" : p.getOrigemDados())
                .dataAtualizacao(p.getDataAtualizacao())
                .dadosDesatualizados(desatualizado)
                .linkRota("https://www.google.com/maps/dir/?api=1&destination=" + destino)
                .build();
    }
}
