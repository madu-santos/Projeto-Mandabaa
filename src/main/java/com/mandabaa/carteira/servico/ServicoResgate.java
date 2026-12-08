package com.mandabaa.carteira.servico;

import com.mandabaa.carteira.dto.ItemResgateDTO;
import com.mandabaa.carteira.dto.RespostaResgateDTO;
import com.mandabaa.carteira.dto.SolicitacaoResgateDTO;
import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.comum.excecao.OfertaIndisponivelExcecao;
import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.comum.excecao.SaldoInsuficienteExcecao;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ServicoResgate {

    public static final String TIPO_CUPOM = "CUPOM";
    public static final String TIPO_CASHBACK = "CASHBACK";

    public static final String SITUACAO_DISPONIVEL = "DISPONIVEL";
    public static final String SITUACAO_UTILIZADO = "UTILIZADO";
    public static final String SITUACAO_EXPIRADO = "EXPIRADO";
    public static final String SITUACAO_PAGAMENTO_PENDENTE = "PAGAMENTO_PENDENTE";
    public static final String SITUACAO_PAGAMENTO_CONFIRMADO = "PAGAMENTO_CONFIRMADO";

    private final RepositorioUsuario repositorioUsuario;
    private final RepositorioOferta repositorioOferta;
    private final RepositorioResgate repositorioResgate;

    /** Valida, registra o resgate e atualiza saldo e estoque de forma atômica. */
    @Transactional
    public RespostaResgateDTO realizarResgate(SolicitacaoResgateDTO solicitacao) {
        validarSolicitacao(solicitacao);

        Usuario usuario = buscarUsuario(solicitacao.getUsuarioId());
        Oferta oferta = buscarOferta(solicitacao.getOfertaId());
        validarDisponibilidade(oferta);
        validarTipoSolicitacao(solicitacao.getTipo(), oferta.getTipo());
        validarChavePix(solicitacao.getTipo(), solicitacao.getChavePix());
        validarSaldo(usuario, oferta);

        int novoSaldo = usuario.getSaldoPontos() - oferta.getCustoPontos();
        String situacao = definirSituacaoInicial(solicitacao.getTipo());
        String codigoComprovante = gerarCodigoComprovante();

        Resgate resgate = criarResgate(usuario, oferta, solicitacao, situacao, codigoComprovante);

        usuario.setSaldoPontos(novoSaldo);
        oferta.setEstoque(oferta.getEstoque() - 1);

        repositorioUsuario.save(usuario);
        repositorioOferta.save(oferta);
        Resgate resgateSalvo = repositorioResgate.save(resgate);

        return RespostaResgateDTO.builder()
                .resgateId(resgateSalvo.getId())
                .situacao(situacao)
                .codigoComprovante(codigoComprovante)
                .novoSaldo(novoSaldo)
                .mensagem(criarMensagem(solicitacao.getTipo(), oferta, novoSaldo))
                .build();
    }

    /** Lista o histórico de resgates do usuário e atualiza cupons vencidos para EXPIRADO. */
    @Transactional
    public List<ItemResgateDTO> listarResgatesDoUsuario(Long usuarioId) {
        if (!repositorioUsuario.existsById(usuarioId)) {
            throw new RecursoNaoEncontradoExcecao("Usuário não encontrado: " + usuarioId);
        }

        return repositorioResgate.findByUsuarioIdOrderByCriadoEmDesc(usuarioId)
                .stream()
                .map(this::expirarCupomSeVencido)
                .map(this::converterParaDTO)
                .toList();
    }

    /** Lista todas as solicitações de cashback pendentes de confirmação de pagamento. */
    @Transactional(readOnly = true)
    public List<ItemResgateDTO> listarCashbacksPendentes() {
        return repositorioResgate.findByTipoAndSituacaoOrderByCriadoEmDesc(TIPO_CASHBACK, SITUACAO_PAGAMENTO_PENDENTE)
                .stream()
                .map(this::converterParaDTO)
                .toList();
    }

    /** Cashbacks pendentes apenas das ofertas da empresa informada. */
    @Transactional(readOnly = true)
    public List<ItemResgateDTO> listarCashbacksPendentes(Long empresaId) {
        return repositorioResgate.findByTipoAndSituacaoOrderByCriadoEmDesc(TIPO_CASHBACK, SITUACAO_PAGAMENTO_PENDENTE)
                .stream()
                .filter(resgate -> empresaId.equals(resgate.getOferta().getEmpresaPortalId()))
                .map(this::converterParaDTO)
                .toList();
    }

    /** Recusa a operação quando o resgate é de uma oferta de outra empresa. */
    @Transactional(readOnly = true)
    public void exigirOfertaDaEmpresa(Long resgateId, Long empresaId) {
        Resgate resgate = repositorioResgate.findById(resgateId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Resgate não encontrado: " + resgateId));
        if (!empresaId.equals(resgate.getOferta().getEmpresaPortalId())) {
            throw new AccessDeniedException("Resgate de outra empresa.");
        }
    }

    /** Um cupom só pode ser marcado como expirado depois que a validade da oferta passou. */
    @Transactional(readOnly = true)
    public void exigirOfertaVencida(Long resgateId) {
        Resgate resgate = repositorioResgate.findById(resgateId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Resgate não encontrado: " + resgateId));
        LocalDate validade = resgate.getOferta().getValidade();
        if (validade == null || !validade.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Este cupom ainda está na validade e não pode ser expirado.");
        }
    }

    /** Atualiza a situação de um cupom (UTILIZADO / EXPIRADO) ou solicitação de cashback (PAGAMENTO_CONFIRMADO). */
    @Transactional
    public ItemResgateDTO atualizarSituacao(Long resgateId, String novaSituacao) {
        if (resgateId == null) {
            throw new IllegalArgumentException("O ID do resgate é obrigatório.");
        }
        String situacaoAlvo = normalizarTipo(novaSituacao);
        if (situacaoAlvo.isBlank()) {
            throw new IllegalArgumentException("Informe a nova situação do resgate.");
        }

        Resgate resgate = repositorioResgate.findById(resgateId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Resgate não encontrado: " + resgateId));

        return switch (situacaoAlvo) {
            case SITUACAO_UTILIZADO -> aplicarUtilizacaoCupom(resgate);
            case SITUACAO_EXPIRADO -> aplicarExpiracaoCupom(resgate);
            case SITUACAO_PAGAMENTO_CONFIRMADO -> aplicarConfirmacaoCashback(resgate);
            default -> throw new IllegalArgumentException(
                    "Situação inválida. Valores permitidos: UTILIZADO, EXPIRADO ou PAGAMENTO_CONFIRMADO.");
        };
    }

    /** Calcula o valor oficial de conversão de pontos para cashback: 100 pontos = R$ 2,00 (R$ 0,02/ponto). */
    public BigDecimal calcularValorCashbackEmReais(Integer pontos) {
        if (pontos == null || pontos <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(pontos)
                .multiply(ServicoCarteira.VALOR_POR_PONTO)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private ItemResgateDTO aplicarUtilizacaoCupom(Resgate resgate) {
        if (!TIPO_CUPOM.equalsIgnoreCase(resgate.getTipo())) {
            throw new IllegalArgumentException("A confirmação de utilização aplica-se apenas a cupons.");
        }
        expirarCupomSeVencido(resgate);
        if (SITUACAO_EXPIRADO.equalsIgnoreCase(resgate.getSituacao())) {
            throw new IllegalArgumentException("Este cupom está expirado e não pode ser utilizado.");
        }
        if (!SITUACAO_DISPONIVEL.equalsIgnoreCase(resgate.getSituacao())) {
            throw new IllegalArgumentException("Este cupom já foi utilizado ou não está disponível.");
        }
        resgate.setSituacao(SITUACAO_UTILIZADO);
        return converterParaDTO(repositorioResgate.save(resgate));
    }

    private ItemResgateDTO aplicarExpiracaoCupom(Resgate resgate) {
        if (!TIPO_CUPOM.equalsIgnoreCase(resgate.getTipo())) {
            throw new IllegalArgumentException("A expiração aplica-se apenas a cupons.");
        }
        if (SITUACAO_UTILIZADO.equalsIgnoreCase(resgate.getSituacao())) {
            throw new IllegalArgumentException("Um cupom já utilizado não pode ser marcado como expirado.");
        }
        resgate.setSituacao(SITUACAO_EXPIRADO);
        return converterParaDTO(repositorioResgate.save(resgate));
    }

    private ItemResgateDTO aplicarConfirmacaoCashback(Resgate resgate) {
        if (!TIPO_CASHBACK.equalsIgnoreCase(resgate.getTipo())) {
            throw new IllegalArgumentException("A confirmação de pagamento aplica-se apenas a solicitações de cashback.");
        }
        if (SITUACAO_PAGAMENTO_CONFIRMADO.equalsIgnoreCase(resgate.getSituacao())) {
            throw new IllegalArgumentException("O pagamento deste cashback já foi confirmado.");
        }
        if (!SITUACAO_PAGAMENTO_PENDENTE.equalsIgnoreCase(resgate.getSituacao())) {
            throw new IllegalArgumentException("Apenas solicitações de cashback pendentes podem ser confirmadas.");
        }
        resgate.setSituacao(SITUACAO_PAGAMENTO_CONFIRMADO);
        return converterParaDTO(repositorioResgate.save(resgate));
    }

    private Resgate expirarCupomSeVencido(Resgate resgate) {
        if (TIPO_CUPOM.equalsIgnoreCase(resgate.getTipo())
                && SITUACAO_DISPONIVEL.equalsIgnoreCase(resgate.getSituacao())
                && resgate.getOferta() != null
                && resgate.getOferta().getValidade() != null
                && resgate.getOferta().getValidade().isBefore(LocalDate.now())) {
            resgate.setSituacao(SITUACAO_EXPIRADO);
            return repositorioResgate.save(resgate);
        }
        return resgate;
    }

    private void validarSolicitacao(SolicitacaoResgateDTO solicitacao) {
        if (solicitacao == null) {
            throw new IllegalArgumentException("A solicitação de resgate não pode ser nula.");
        }
        if (solicitacao.getUsuarioId() == null || solicitacao.getOfertaId() == null) {
            throw new IllegalArgumentException("Informe o usuário e a oferta para realizar o resgate.");
        }
        if (solicitacao.getTipo() == null || solicitacao.getTipo().isBlank()) {
            throw new IllegalArgumentException("Informe o tipo de resgate (CUPOM ou CASHBACK).");
        }
    }

    private Usuario buscarUsuario(Long usuarioId) {
        return repositorioUsuario.findById(usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário não encontrado: " + usuarioId));
    }

    private Oferta buscarOferta(Long ofertaId) {
        return repositorioOferta.findById(ofertaId)
                .orElseThrow(() -> new OfertaIndisponivelExcecao("Oferta não encontrada ou indisponível."));
    }

    private void validarDisponibilidade(Oferta oferta) {
        if (oferta.getAtiva() == null || !oferta.getAtiva()) {
            throw new OfertaIndisponivelExcecao("Esta oferta está inativa.");
        }
        if (oferta.getEstoque() == null || oferta.getEstoque() <= 0) {
            throw new OfertaIndisponivelExcecao("Esta oferta está esgotada.");
        }
        if (oferta.getValidade() != null && oferta.getValidade().isBefore(LocalDate.now())) {
            throw new OfertaIndisponivelExcecao("Esta oferta está vencida.");
        }
        if (oferta.getInicioValidade() != null && oferta.getInicioValidade().isAfter(LocalDate.now())) {
            throw new OfertaIndisponivelExcecao("Esta promoção ainda não começou.");
        }
        if (oferta.getCustoPontos() == null || oferta.getCustoPontos() <= 0) {
            throw new OfertaIndisponivelExcecao("O custo da oferta está inválido.");
        }
    }

    private void validarTipoSolicitacao(String tipoSolicitacao, String tipoOferta) {
        String tipoPedido = normalizarTipo(tipoSolicitacao);
        String tipoCadastrado = normalizarTipo(tipoOferta);
        if (!tipoPedido.equals(TIPO_CUPOM) && !tipoPedido.equals(TIPO_CASHBACK)) {
            throw new IllegalArgumentException("Tipo de resgate inválido. Use CUPOM ou CASHBACK.");
        }
        if (!tipoPedido.equals(tipoCadastrado)) {
            throw new IllegalArgumentException("O tipo de resgate não corresponde ao tipo da oferta.");
        }
    }

    private void validarChavePix(String tipo, String chavePix) {
        if (normalizarTipo(tipo).equals(TIPO_CASHBACK) && (chavePix == null || chavePix.isBlank())) {
            throw new IllegalArgumentException("Informe a chave PIX para solicitar cashback.");
        }
        if (normalizarTipo(tipo).equals(TIPO_CASHBACK)) {
            com.mandabaa.comum.Validacoes.exigirTamanho(chavePix, "A chave PIX");
            if (!com.mandabaa.comum.Validacoes.chavePixValida(chavePix)) {
                throw new IllegalArgumentException(
                        "Chave PIX inválida. Use e-mail, CPF, CNPJ, telefone ou chave aleatória.");
            }
        }
    }

    private void validarSaldo(Usuario usuario, Oferta oferta) {
        if (usuario.getSaldoPontos() == null || usuario.getSaldoPontos() < oferta.getCustoPontos()) {
            int saldoAtual = usuario.getSaldoPontos() == null ? 0 : usuario.getSaldoPontos();
            int faltantes = Math.max(0, oferta.getCustoPontos() - saldoAtual);
            throw new SaldoInsuficienteExcecao("Saldo insuficiente. Faltam " + faltantes + " pontos.");
        }
    }

    private String definirSituacaoInicial(String tipo) {
        return normalizarTipo(tipo).equals(TIPO_CUPOM) ? SITUACAO_DISPONIVEL : SITUACAO_PAGAMENTO_PENDENTE;
    }

    private String gerarCodigoComprovante() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }

    private Resgate criarResgate(Usuario usuario, Oferta oferta, SolicitacaoResgateDTO solicitacao,
                                 String situacao, String codigoComprovante) {
        String formaRecebimento = normalizarTipo(solicitacao.getTipo()).equals(TIPO_CASHBACK)
                ? solicitacao.getChavePix().trim() : null;

        return Resgate.builder()
                .usuario(usuario)
                .oferta(oferta)
                .tipo(normalizarTipo(solicitacao.getTipo()))
                .situacao(situacao)
                .codigoComprovante(codigoComprovante)
                .formaRecebimento(formaRecebimento)
                .pontosDescontados(oferta.getCustoPontos())
                .criadoEm(LocalDateTime.now())
                .build();
    }

    private String criarMensagem(String tipo, Oferta oferta, int novoSaldo) {
        if (normalizarTipo(tipo).equals(TIPO_CUPOM)) {
            return "Resgate realizado com sucesso! Seu cupom está disponível. Saldo: " + novoSaldo + " pontos.";
        }
        if (oferta.getValorCashback() == null && oferta.getPercentualCashback() != null) {
            return "Cashback de " + oferta.getPercentualCashback().stripTrailingZeros().toPlainString()
                    + "% da compra (até R$ "
                    + String.format("%.2f", calcularValorCashbackEmReais(oferta.getCustoPontos())).replace(".", ",")
                    + ") solicitado! O pagamento via PIX está pendente de confirmação. Saldo: " + novoSaldo + " pontos.";
        }
        BigDecimal valor = oferta.getValorCashback() != null
                ? oferta.getValorCashback()
                : calcularValorCashbackEmReais(oferta.getCustoPontos());
        return "Cashback de R$ " + String.format("%.2f", valor).replace(".", ",")
                + " solicitado! O pagamento via PIX está pendente de confirmação. Saldo: " + novoSaldo + " pontos.";
    }

    private ItemResgateDTO converterParaDTO(Resgate resgate) {
        BigDecimal valorCashback = null;
        BigDecimal percentualCashback = null;
        if (TIPO_CASHBACK.equalsIgnoreCase(resgate.getTipo())) {
            Oferta oferta = resgate.getOferta();
            if (oferta.getValorCashback() != null) {
                valorCashback = oferta.getValorCashback();
            } else if (oferta.getPercentualCashback() != null) {
                percentualCashback = oferta.getPercentualCashback();
            } else {
                valorCashback = calcularValorCashbackEmReais(resgate.getPontosDescontados());
            }
        }

        return ItemResgateDTO.builder()
                .resgateId(resgate.getId())
                .tituloOferta(resgate.getOferta().getTitulo())
                .parceiro(resgate.getOferta().getParceiro())
                .tipo(resgate.getTipo())
                .situacao(resgate.getSituacao())
                .codigoComprovante(resgate.getCodigoComprovante())
                .formaRecebimento(resgate.getFormaRecebimento())
                .pontosDescontados(resgate.getPontosDescontados())
                .valorCashback(valorCashback)
                .percentualCashback(percentualCashback)
                .validade(resgate.getOferta().getValidade())
                .criadoEm(resgate.getCriadoEm())
                .build();
    }

    private String normalizarTipo(String tipo) {
        return tipo == null ? "" : tipo.trim().toUpperCase();
    }
}
