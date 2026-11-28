package com.mandabaa.pontos.servico;

import com.mandabaa.pontos.dto.PontoColetaDTO;
import com.mandabaa.pontos.entidade.PontoColeta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Testes unitários da US02 — Busca de Pontos de Coleta Próximos.
 * Escritos ANTES da regra de negócio (fase RED), a partir dos critérios de aceitação do Notion.
 * CA1 a CA8 seguem a ordem dos itens da história.
 */
@ExtendWith(MockitoExtension.class)
class ServicoBuscaPontosTest {

    private static final ZoneId FUSO = ZoneId.of("America/Fortaleza");
    /** Quarta-feira, 02/12/2026, 10h00 no fuso da Paraíba. */
    private static final Instant AGORA = Instant.parse("2026-12-02T13:00:00Z");
    private static final LocalDate HOJE = LocalDate.of(2026, 12, 2);

    /** Localização do usuário nos testes (centro de Rio Tinto). */
    private static final double LAT = -6.8028;
    private static final double LON = -35.0778;

    @Mock
    private RepositorioPontoColeta repositorioPontoColeta;

    private ServicoBuscaPontos servico;

    @BeforeEach
    void prepararServico() {
        servico = new ServicoBuscaPontos(repositorioPontoColeta, Clock.fixed(AGORA, FUSO));
    }

    private PontoColeta.PontoColetaBuilder pontoCompleto(long id, String nome, Double lat, Double lon) {
        return PontoColeta.builder().id(id).nome(nome).endereco("Rua das Flores, 10").bairro("Centro")
                .cidade("Rio Tinto").cep("58297-000").latitude(lat).longitude(lon)
                .diasFuncionamento("MONDAY,TUESDAY,WEDNESDAY,THURSDAY,FRIDAY")
                .horarioAbertura(LocalTime.of(8, 0)).horarioFechamento(LocalTime.of(17, 0))
                .condicoesRecebimento("Garrafas limpas e amassadas").limiteEntregaKg(20.0)
                .verificado(true).dataVerificacao(HOJE.minusDays(20))
                .origemDados("Cadastro da cooperativa").dataAtualizacao(HOJE.minusDays(10));
    }

    private void comPontos(PontoColeta... pontos) {
        when(repositorioPontoColeta.findAll()).thenReturn(List.of(pontos));
    }

    private PontoColetaDTO unicoResultado(PontoColeta ponto) {
        comPontos(ponto);
        List<PontoColetaDTO> resultado = servico.buscarProximos(LAT, LON);
        assertEquals(1, resultado.size());
        return resultado.get(0);
    }

    // ---------- CA1: pontos próximos a partir da localização ----------

    @Test
    @DisplayName("CA1: devolve os pontos num raio de 10 km, do mais perto para o mais longe")
    void deveListarPontosProximosOrdenadosPorDistancia() {
        // GIVEN
        PontoColeta longe = pontoCompleto(1, "Mamanguape", -6.8386, -35.1261).build();       // ~6,7 km
        PontoColeta perto = pontoCompleto(2, "Rio Tinto", -6.8050, -35.0790).build();        // ~0,3 km
        PontoColeta foraDoRaio = pontoCompleto(3, "João Pessoa", -7.1195, -34.8450).build(); // ~44 km
        comPontos(longe, perto, foraDoRaio);

        // WHEN
        List<PontoColetaDTO> resultado = servico.buscarProximos(LAT, LON);

        // THEN
        assertEquals(List.of("Rio Tinto", "Mamanguape"), resultado.stream().map(PontoColetaDTO::getNome).toList());
        assertEquals(0.3, resultado.get(0).getDistanciaKm(), 0.1);
        assertEquals(6.7, resultado.get(1).getDistanciaKm(), 0.3);
    }

    @Test
    @DisplayName("CA1: sem nenhum ponto no raio, devolve lista vazia")
    void deveDevolverListaVaziaQuandoNaoHaPontoNoRaio() {
        // GIVEN
        comPontos(pontoCompleto(1, "João Pessoa", -7.1195, -34.8450).build());

        // WHEN / THEN
        assertTrue(servico.buscarProximos(LAT, LON).isEmpty());
    }

    @Test
    @DisplayName("CA1: ponto sem coordenadas não entra na busca por proximidade")
    void deveIgnorarPontoSemCoordenadasNaProximidade() {
        comPontos(pontoCompleto(1, "Sem GPS", null, null).build());

        assertTrue(servico.buscarProximos(LAT, LON).isEmpty());
    }

    @ParameterizedTest(name = "latitude={0} longitude={1}")
    @CsvSource(value = {"null,-35.0", "-6.8,null", "-91,-35.0", "91,-35.0", "-6.8,-181", "-6.8,181"}, nullValues = "null")
    @DisplayName("CA1: localização ausente ou impossível é recusada sem consultar o banco")
    void deveRecusarCoordenadasInvalidas(Double latitude, Double longitude) {
        assertThrows(IllegalArgumentException.class, () -> servico.buscarProximos(latitude, longitude));
        verifyNoInteractions(repositorioPontoColeta);
    }

    // ---------- CA2: busca manual por bairro, cidade ou CEP ----------

    @ParameterizedTest(name = "termo={0}")
    @ValueSource(strings = {"Centro", "centro", "RIO TINTO", "rio", "58297-000", "58297000", "58297"})
    @DisplayName("CA2: encontra por bairro, cidade ou CEP, sem depender de maiúsculas ou traço")
    void deveEncontrarPorBairroCidadeOuCep(String termo) {
        // GIVEN
        comPontos(pontoCompleto(1, "Cooperativa Verde", -6.8, -35.0).build());

        // WHEN
        List<PontoColetaDTO> resultado = servico.buscarPorLocalidade(termo);

        // THEN
        assertEquals(1, resultado.size());
        assertNull(resultado.get(0).getDistanciaKm());
    }

    @Test
    @DisplayName("CA2: busca ignora acentos (joao pessoa encontra João Pessoa)")
    void deveIgnorarAcentosNaBuscaManual() {
        comPontos(pontoCompleto(1, "Ecoponto", -7.1, -34.8).cidade("João Pessoa").build());

        assertEquals(1, servico.buscarPorLocalidade("joao pessoa").size());
    }

    @Test
    @DisplayName("CA2: localidade sem pontos devolve lista vazia")
    void deveDevolverListaVaziaQuandoLocalidadeNaoTemPontos() {
        comPontos(pontoCompleto(1, "Cooperativa Verde", -6.8, -35.0).build());

        assertTrue(servico.buscarPorLocalidade("Campina Grande").isEmpty());
    }

    @ParameterizedTest(name = "termo=[{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "a"})
    @DisplayName("CA2: termo vazio ou curto demais é recusado")
    void deveRecusarTermoVazioOuCurto(String termo) {
        assertThrows(IllegalArgumentException.class, () -> servico.buscarPorLocalidade(termo));
        verifyNoInteractions(repositorioPontoColeta);
    }

    // ---------- CA3: endereço, horário, condições e limite ----------

    @Test
    @DisplayName("CA3: apresenta endereço, horário, condições e limite de entrega")
    void deveApresentarDadosCompletosDoPonto() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Cooperativa Verde", LAT, LON).build());

        assertEquals("Rua das Flores, 10", dto.getEndereco());
        assertEquals("Seg, Ter, Qua, Qui, Sex • 08:00 às 17:00", dto.getHorarioFuncionamento());
        assertEquals("Garrafas limpas e amassadas", dto.getCondicoesRecebimento());
        assertEquals("Até 20 kg por entrega", dto.getLimiteEntrega());
    }

    // ---------- CA4: ausente ou desatualizado = indisponível ----------

    @Test
    @DisplayName("CA4: informação ausente aparece como Indisponível")
    void deveMarcarInformacaoAusenteComoIndisponivel() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Incompleto", LAT, LON)
                .horarioAbertura(null).condicoesRecebimento(" ").limiteEntregaKg(null).origemDados(null).build());

        assertEquals("Indisponível", dto.getHorarioFuncionamento());
        assertEquals("Indisponível", dto.getCondicoesRecebimento());
        assertEquals("Indisponível", dto.getLimiteEntrega());
        assertEquals("Indisponível", dto.getOrigemDados());
        assertEquals("INDISPONIVEL", dto.getStatusFuncionamento());
    }

    @Test
    @DisplayName("CA4: dados com mais de 90 dias não são apresentados como confirmados")
    void deveTratarDadosDesatualizadosComoIndisponiveis() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Antigo", LAT, LON)
                .dataAtualizacao(HOJE.minusDays(91)).build());

        assertTrue(dto.getDadosDesatualizados());
        assertEquals("Indisponível", dto.getHorarioFuncionamento());
        assertEquals("Indisponível", dto.getCondicoesRecebimento());
        assertEquals("Indisponível", dto.getLimiteEntrega());
        assertEquals("INDISPONIVEL", dto.getStatusFuncionamento());
    }

    @Test
    @DisplayName("CA4 (limite): com exatamente 90 dias o dado ainda é válido")
    void deveConsiderarAtualizadoComExatamenteNoventaDias() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Limite", LAT, LON)
                .dataAtualizacao(HOJE.minusDays(90)).build());

        assertFalse(dto.getDadosDesatualizados());
        assertEquals("ABERTO", dto.getStatusFuncionamento());
    }

    @Test
    @DisplayName("CA4: sem data de atualização, o dado é tratado como desatualizado")
    void deveTratarSemDataDeAtualizacaoComoDesatualizado() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Sem data", LAT, LON).dataAtualizacao(null).build());

        assertTrue(dto.getDadosDesatualizados());
        assertEquals("Indisponível", dto.getHorarioFuncionamento());
    }

    // ---------- CA5: rota em aplicativo de navegação ----------

    @Test
    @DisplayName("CA5: gera link de rota para o ponto")
    void deveGerarLinkDeRota() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Cooperativa Verde", LAT, LON).build());

        assertEquals("https://www.google.com/maps/dir/?api=1&destination=-6.8028,-35.0778", dto.getLinkRota());
    }

    @Test
    @DisplayName("CA5: sem coordenadas, a rota usa o endereço")
    void deveGerarRotaPeloEnderecoQuandoNaoHaCoordenadas() {
        comPontos(pontoCompleto(1, "Sem GPS", null, null).build());

        String link = servico.buscarPorLocalidade("Centro").get(0).getLinkRota();

        assertEquals("https://www.google.com/maps/dir/?api=1&destination=Rua+das+Flores%2C+10%2C+Rio+Tinto", link);
    }

    // ---------- CA6: pontos verificados ----------

    @Test
    @DisplayName("CA6: ponto com registro de verificação é identificado, com a data")
    void deveIdentificarPontoVerificado() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Verificado", LAT, LON).build());

        assertTrue(dto.getVerificado());
        assertEquals(HOJE.minusDays(20), dto.getDataVerificacao());
    }

    @Test
    @DisplayName("CA6: sem registro (data) de verificação, o ponto não é apresentado como verificado")
    void naoDeveApresentarComoVerificadoSemRegistro() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Sem registro", LAT, LON).dataVerificacao(null).build());

        assertFalse(dto.getVerificado());
    }

    // ---------- CA7: status de funcionamento ----------

    @Test
    @DisplayName("CA7: dentro do dia e horário, o status é ABERTO")
    void deveIndicarAbertoDentroDoHorario() {
        assertEquals("ABERTO", unicoResultado(pontoCompleto(1, "A", LAT, LON).build()).getStatusFuncionamento());
    }

    @ParameterizedTest(name = "dias={0} abre={1} fecha={2}")
    @CsvSource({
            "WEDNESDAY,11:00,17:00",
            "WEDNESDAY,07:00,10:00",
            "MONDAY,08:00,17:00"
    })
    @DisplayName("CA7: fora do dia ou do horário, o status é FECHADO")
    void deveIndicarFechadoForaDoHorario(String dias, LocalTime abre, LocalTime fecha) {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "F", LAT, LON)
                .diasFuncionamento(dias).horarioAbertura(abre).horarioFechamento(fecha).build());

        assertEquals("FECHADO", dto.getStatusFuncionamento());
    }

    // ---------- Defeitos encontrados na reavaliação ----------

    @Test
    @DisplayName("Coordenada que não é um número (NaN) é recusada")
    void deveRecusarCoordenadaNaN() {
        assertThrows(IllegalArgumentException.class, () -> servico.buscarProximos(Double.NaN, Double.NaN));
        verifyNoInteractions(repositorioPontoColeta);
    }

    @ParameterizedTest(name = "dias={0}")
    @ValueSource(strings = {"SEGUNDA", "MONDAY,XYZ", ","})
    @DisplayName("Dias cadastrados errado não derrubam a busca: o horário aparece como Indisponível")
    void naoDeveFalharQuandoDiasEstaoCadastradosErrado(String dias) {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Cadastro errado", LAT, LON)
                .diasFuncionamento(dias).build());

        assertEquals("Indisponível", dto.getHorarioFuncionamento());
        assertEquals("INDISPONIVEL", dto.getStatusFuncionamento());
    }

    // ---------- CA8: origem e atualização ----------

    @Test
    @DisplayName("CA8: informa a origem e a data de atualização dos dados")
    void deveInformarOrigemEAtualizacao() {
        PontoColetaDTO dto = unicoResultado(pontoCompleto(1, "Cooperativa Verde", LAT, LON).build());

        assertEquals("Cadastro da cooperativa", dto.getOrigemDados());
        assertEquals(HOJE.minusDays(10), dto.getDataAtualizacao());
    }
}
