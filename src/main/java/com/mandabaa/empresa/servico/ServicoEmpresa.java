package com.mandabaa.empresa.servico;

import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import com.mandabaa.coletas.entidade.Coleta;
import com.mandabaa.coletas.repositorio.RepositorioColeta;
import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.empresa.dto.EmpresaPublicaDTO;
import com.mandabaa.empresa.dto.LoteColetaDTO;
import com.mandabaa.empresa.dto.NovaOfertaDTO;
import com.mandabaa.empresa.dto.RelatorioEsgDTO;
import com.mandabaa.empresa.dto.RespostaAuthEmpresaDTO;
import com.mandabaa.empresa.dto.RespostaValidacaoCupomDTO;
import com.mandabaa.empresa.dto.SolicitacaoCadastroEmpresaDTO;
import com.mandabaa.empresa.dto.SolicitacaoLoginEmpresaDTO;
import com.mandabaa.empresa.dto.SolicitacaoLoteDTO;
import com.mandabaa.empresa.dto.ValidacaoCupomDTO;
import com.mandabaa.empresa.entidade.Empresa;
import com.mandabaa.empresa.entidade.OrdemColetaLote;
import com.mandabaa.empresa.repositorio.RepositorioEmpresa;
import com.mandabaa.empresa.repositorio.RepositorioOrdemColetaLote;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.pontos.repositorio.RepositorioPontoColeta;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ServicoEmpresa {

    private static final String TIPO_TOKEN_PADRAO = "Bearer";
    private static final String LOTE_SOLICITADO = "SOLICITADO";
    private static final String LOTE_RETIRADO = "RETIRADO";
    private static final double PESO_MAXIMO_LOTE_KG = 10_000;
    private static final int ESTOQUE_MAXIMO = 100_000;
    private static final double PONTOS_POR_KG = 50.0;
    private static final BigDecimal REAIS_POR_PONTO = new BigDecimal("0.02");
    private static final int CUSTO_MINIMO_PONTOS = 50;
    private static final int CUSTO_MAXIMO_PONTOS = 100_000;
    private static final int VALIDADE_MAXIMA_ANOS = 5;
    private static final int TAMANHO_MINIMO_SENHA = 6;

    private final RepositorioOferta repositorioOferta;
    private final RepositorioResgate repositorioResgate;
    private final RepositorioColeta repositorioColeta;
    private final RepositorioOrdemColetaLote repositorioOrdemColetaLote;
    private final RepositorioEmpresa repositorioEmpresa;
    private final PasswordEncoder passwordEncoder;
    private final ProvedorTokenJwt provedorTokenJwt;
    private final RepositorioPontoColeta repositorioPontoColeta;

    public ServicoEmpresa(RepositorioOferta repositorioOferta,
                          RepositorioResgate repositorioResgate,
                          RepositorioColeta repositorioColeta,
                          RepositorioOrdemColetaLote repositorioOrdemColetaLote,
                          RepositorioEmpresa repositorioEmpresa,
                          PasswordEncoder passwordEncoder,
                          ProvedorTokenJwt provedorTokenJwt,
                          RepositorioPontoColeta repositorioPontoColeta) {
        this.repositorioOferta = repositorioOferta;
        this.repositorioResgate = repositorioResgate;
        this.repositorioColeta = repositorioColeta;
        this.repositorioOrdemColetaLote = repositorioOrdemColetaLote;
        this.repositorioEmpresa = repositorioEmpresa;
        this.passwordEncoder = passwordEncoder;
        this.provedorTokenJwt = provedorTokenJwt;
        this.repositorioPontoColeta = repositorioPontoColeta;
    }

    /* ================================================================
       1. AUTENTICAÇÃO DA EMPRESA (LOGIN & CADASTRO)
       ================================================================ */
    @Transactional
    public RespostaAuthEmpresaDTO autenticarEmpresa(SolicitacaoLoginEmpresaDTO solicitacao) {
        if (solicitacao == null || solicitacao.getLogin() == null || solicitacao.getLogin().isBlank()) {
            throw new IllegalArgumentException("E-mail corporativo ou CNPJ é obrigatório.");
        }
        if (solicitacao.getSenha() == null || solicitacao.getSenha().isBlank()) {
            throw new IllegalArgumentException("Senha é obrigatória.");
        }

        String loginLimpo = solicitacao.getLogin().trim().toLowerCase();
        String cnpjLimpo = solicitacao.getLogin().replaceAll("[^0-9]", "");

        Empresa empresa = repositorioEmpresa.findByEmail(loginLimpo)
                .or(() -> repositorioEmpresa.findByCnpj(cnpjLimpo))
                .or(() -> repositorioEmpresa.findByEmailOrCnpj(loginLimpo, cnpjLimpo))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Empresa não encontrada com as credenciais informadas."));

        validarESincronizarSenhaEmpresa(empresa, solicitacao.getSenha().trim());

        return montarRespostaAuthEmpresa(empresa, "Autenticação empresarial realizada com sucesso!");
    }

    @Transactional
    public RespostaAuthEmpresaDTO cadastrarEmpresa(SolicitacaoCadastroEmpresaDTO solicitacao) {
        if (solicitacao == null) {
            throw new IllegalArgumentException("Dados de cadastro da empresa não informados.");
        }
        if (solicitacao.getNomeFantasia() == null || solicitacao.getNomeFantasia().trim().length() < 2) {
            throw new IllegalArgumentException("Nome Fantasia deve ter pelo menos 2 caracteres.");
        }
        if (solicitacao.getCnpj() == null || solicitacao.getCnpj().replaceAll("[^0-9]", "").length() != 14) {
            throw new IllegalArgumentException("CNPJ inválido. Informe os 14 dígitos.");
        }
        validarTamanho(solicitacao.getNomeFantasia(), "O nome fantasia");
        validarTamanho(solicitacao.getRazaoSocial(), "A razão social");
        validarTamanho(solicitacao.getRamoAtuacao(), "O ramo de atuação");
        validarTamanho(solicitacao.getDescricao(), "A descrição");
        if (!com.mandabaa.comum.Validacoes.emailValido(solicitacao.getEmail())) {
            throw new IllegalArgumentException("E-mail corporativo inválido.");
        }
        if (solicitacao.getSenha() == null || solicitacao.getSenha().trim().length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalArgumentException("Senha deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres.");
        }
        if (solicitacao.getNomeFantasia().toLowerCase().contains("mandabaa")) {
            throw new IllegalArgumentException("O nome \"Mandabaa\" é reservado à plataforma.");
        }

        String emailLimpo = solicitacao.getEmail().trim().toLowerCase();
        if (repositorioEmpresa.existsByEmail(emailLimpo)) {
            throw new IllegalArgumentException("Já existe uma empresa cadastrada com este e-mail.");
        }

        String cnpjLimpo = solicitacao.getCnpj().replaceAll("[^0-9]", "");
        if (repositorioEmpresa.existsByCnpj(cnpjLimpo)) {
            throw new IllegalArgumentException("Já existe uma empresa cadastrada com este CNPJ.");
        }

        Empresa nova = Empresa.builder()
                .nomeFantasia(nomeSemRepeticao(solicitacao.getNomeFantasia().trim(), cnpjLimpo))
                .razaoSocial(solicitacao.getRazaoSocial() != null ? solicitacao.getRazaoSocial().trim() : solicitacao.getNomeFantasia().trim())
                .cnpj(cnpjLimpo)
                .email(emailLimpo)
                .senha(passwordEncoder.encode(solicitacao.getSenha().trim()))
                .ramoAtuacao(solicitacao.getRamoAtuacao() != null ? solicitacao.getRamoAtuacao().trim() : "Comércio / Varejo")
                .descricao(solicitacao.getDescricao())
                .criadoEm(LocalDate.now())
                .build();

        nova = repositorioEmpresa.save(nova);

        return montarRespostaAuthEmpresa(nova, "Empresa parceira cadastrada com sucesso! Boas-vindas à rede Mandabaa.");
    }

    /** Duas empresas não aparecem para o cidadão com o mesmo nome: a segunda leva o final do CNPJ. */
    private String nomeSemRepeticao(String nome, String cnpj) {
        if (!repositorioEmpresa.existsByNomeFantasiaIgnoreCase(nome)) {
            return nome;
        }
        String sufixo = " (CNPJ final " + cnpj.substring(cnpj.length() - 6) + ")";
        int limite = com.mandabaa.comum.Validacoes.TAMANHO_MAXIMO_TEXTO - sufixo.length();
        return nome.substring(0, Math.min(nome.length(), limite)) + sufixo;
    }

    private void validarESincronizarSenhaEmpresa(Empresa empresa, String senhaInformada) {
        String senhaSalva = empresa.getSenha();
        if (senhaSalva == null) {
            throw new IllegalArgumentException("Senha incorreta.");
        }

        boolean senhaValida;
        if (isHashBcrypt(senhaSalva)) {
            senhaValida = passwordEncoder.matches(senhaInformada, senhaSalva);
        } else {
            senhaValida = senhaSalva.equals(senhaInformada);
            if (senhaValida) {
                empresa.setSenha(passwordEncoder.encode(senhaInformada));
                repositorioEmpresa.save(empresa);
            }
        }

        if (!senhaValida) {
            throw new IllegalArgumentException("Senha incorreta.");
        }
    }

    private boolean isHashBcrypt(String senha) {
        return senha.startsWith("$2a$") || senha.startsWith("$2b$") || senha.startsWith("$2y$");
    }

    private RespostaAuthEmpresaDTO montarRespostaAuthEmpresa(Empresa empresa, String mensagem) {
        Usuario principalEmpresa = Usuario.builder()
                .id(empresa.getId())
                .nome(empresa.getNomeFantasia())
                .email(empresa.getEmail())
                .perfil(Perfil.EMPRESA)
                .build();

        String token = provedorTokenJwt.gerarToken(principalEmpresa);

        return RespostaAuthEmpresaDTO.builder()
                .empresaId(empresa.getId())
                .nomeFantasia(empresa.getNomeFantasia())
                .razaoSocial(empresa.getRazaoSocial())
                .cnpj(empresa.getCnpj())
                .email(empresa.getEmail())
                .ramoAtuacao(empresa.getRamoAtuacao())
                .token(token)
                .tipo(TIPO_TOKEN_PADRAO)
                .mensagem(mensagem)
                .build();
    }

    /* ================================================================
       2. LISTAGEM PÚBLICA DE EMPRESAS (PARA O CIDADÃO VER NO APP)
       ================================================================ */
    @Transactional(readOnly = true)
    public List<EmpresaPublicaDTO> listarEmpresasPublicas() {
        List<Empresa> empresas = repositorioEmpresa.findAll();
        List<Oferta> todasOfertas = repositorioOferta.findAll();

        return empresas.stream().map(emp -> {
            long totalOfertas = todasOfertas.stream()
                    .filter(o -> pertenceNosRelatorios(o, emp) && Boolean.TRUE.equals(o.getAtiva()))
                    .count();

            double petViabilizado = calcularPetKg(emp, resgatesDe(emp, todasOfertas));

            return EmpresaPublicaDTO.builder()
                    .id(emp.getId())
                    .nomeFantasia(emp.getNomeFantasia())
                    .ramoAtuacao(emp.getRamoAtuacao())
                    .descricao(emp.getDescricao())
                    .totalOfertasDisponiveis((int) totalOfertas)
                    .totalPetViabilizadoKg(Math.round(petViabilizado * 10.0) / 10.0)
                    .build();
        }).collect(Collectors.toList());
    }

    /* ================================================================
       3. CERTIFICADO E RELATÓRIO ESG EXCLUSIVO POR EMPRESA
       ================================================================ */
    @Transactional(readOnly = true)
    public RelatorioEsgDTO gerarRelatorioEsg(Long empresaId) {
        if (empresaId == null) {
            throw new IllegalArgumentException("Apenas empresas autenticadas podem acessar seu Certificado de Impacto ESG.");
        }

        Empresa empresa = repositorioEmpresa.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Empresa não encontrada com ID: " + empresaId));

        String nomeEmpresa = empresa.getNomeFantasia();

        // 1. Busca ofertas daquela empresa
        List<Oferta> ofertasEmpresa = repositorioOferta.findAll().stream()
                .filter(o -> pertenceNosRelatorios(o, empresa))
                .collect(Collectors.toList());

        // 2. Busca resgates vinculados às ofertas dessa empresa
        List<Resgate> resgatesEmpresa = resgatesDe(empresa, ofertasEmpresa);

        double petBeneficiosKg = calcularPetViaBeneficios(resgatesEmpresa);
        double petLotesKg = calcularPetViaLotes(empresa);
        double totalPetKg = Math.max(petBeneficiosKg, petLotesKg);

        // Fórmulas ambientais oficiais
        double co2Evitado = totalPetKg * 1.5;
        double energiaKwh = totalPetKg * 5.6;
        double aguaLitros = totalPetKg * 15.0;
        double aterroM3   = totalPetKg * 0.002;
        double arvores    = totalPetKg * 0.02;

        int totalCuponsValidados = (int) resgatesEmpresa.stream()
                .filter(r -> "UTILIZADO".equalsIgnoreCase(r.getSituacao()))
                .count();

        // Código de autenticidade único para auditoria do certificado
        String hashCertificado = "MDB-ESG-" + empresa.getId() + "-" + LocalDate.now().getYear() + "-"
                + UUID.nameUUIDFromBytes((empresa.getCnpj() + empresa.getId()).getBytes()).toString().substring(0, 8).toUpperCase();

        return RelatorioEsgDTO.builder()
                .empresaId(empresa.getId())
                .nomeFantasia(empresa.getNomeFantasia())
                .razaoSocial(empresa.getRazaoSocial())
                .cnpj(empresa.getCnpj())
                .codigoAutenticidadeCertificado(hashCertificado)
                .dataEmissao(LocalDate.now())
                .totalPetRecolhidoKg(Math.round(totalPetKg * 10.0) / 10.0)
                .petViaBeneficiosKg(Math.round(petBeneficiosKg * 10.0) / 10.0)
                .petViaLotesKg(Math.round(petLotesKg * 10.0) / 10.0)
                .co2EvitadoKg(Math.round(co2Evitado * 10.0) / 10.0)
                .energiaPoupadaKwh(Math.round(energiaKwh * 10.0) / 10.0)
                .aguaEconomizadaLitros(Math.round(aguaLitros * 10.0) / 10.0)
                .espacoAterroEvitadoM3(Math.round(aterroM3 * 1000.0) / 1000.0)
                .equivalenteArvoresSalvas(Math.round(arvores * 10.0) / 10.0)
                .totalCuponsCadastrados(ofertasEmpresa.size())
                .totalCuponsResgatados(resgatesEmpresa.size())
                .totalCuponsValidados(totalCuponsValidados)
                .build();
    }

    private List<Resgate> resgatesDe(Empresa empresa, List<Oferta> ofertas) {
        List<Long> ids = ofertas.stream()
                .filter(o -> pertenceNosRelatorios(o, empresa))
                .map(Oferta::getId)
                .toList();
        return repositorioResgate.findAll().stream()
                .filter(r -> ids.contains(r.getOferta().getId()))
                .toList();
    }

    /**
     * Estimativa de PET. Os pontos usados nos benefícios nascem do PET entregue nos pontos de coleta,
     * e os lotes retiram esse mesmo PET: somar os dois contaria o material duas vezes. Vale o maior.
     */
    private double calcularPetKg(Empresa empresa, List<Resgate> resgates) {
        return Math.max(calcularPetViaBeneficios(resgates), calcularPetViaLotes(empresa));
    }

    /** Pontos dos benefícios efetivamente usados ou pagos (50 pontos = 1 kg). */
    private double calcularPetViaBeneficios(List<Resgate> resgates) {
        return resgates.stream()
                .filter(r -> "UTILIZADO".equalsIgnoreCase(r.getSituacao())
                        || "PAGAMENTO_CONFIRMADO".equalsIgnoreCase(r.getSituacao()))
                .mapToInt(r -> r.getPontosDescontados() != null ? r.getPontosDescontados() : 0)
                .sum() / PONTOS_POR_KG;
    }

    /** Lotes com retirada confirmada. Lote só solicitado não conta. */
    private double calcularPetViaLotes(Empresa empresa) {
        return repositorioOrdemColetaLote.findAll().stream()
                .filter(l -> empresa.getId().equals(l.getEmpresaId()) && LOTE_RETIRADO.equals(l.getStatus()))
                .mapToDouble(l -> l.getPesoKg() != null ? l.getPesoKg() : 0.0)
                .sum();
    }

    /* ================================================================
       4. GESTÃO DE OFERTAS PELA EMPRESA (US04)
       ================================================================ */
    @Transactional
    public Oferta cadastrarOferta(NovaOfertaDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados da oferta não informados.");
        }
        if (dto.getTitulo() == null || dto.getTitulo().trim().isEmpty()) {
            throw new IllegalArgumentException("Título da oferta é obrigatório.");
        }
        validarCusto(dto.getCustoPontos());
        validarQuantidade(dto.getEstoque());

        validarDetalhesDaOferta(dto);

        String nomeParceiro = "Empresa Parceira";
        if (dto.getEmpresaId() != null) {
            Optional<Empresa> emp = repositorioEmpresa.findById(dto.getEmpresaId());
            if (emp.isPresent()) {
                nomeParceiro = emp.get().getNomeFantasia();
            }
        } else if (dto.getParceiro() != null && !dto.getParceiro().isBlank()) {
            nomeParceiro = dto.getParceiro().trim();
        }

        String tipo = (dto.getTipo() != null && dto.getTipo().equalsIgnoreCase("CASHBACK"))
                ? "CASHBACK" : "CUPOM";

        Oferta nova = Oferta.builder()
                .parceiro(nomeParceiro)
                .titulo(dto.getTitulo().trim())
                .descricao(dto.getDescricao())
                .condicoes(dto.getCondicoes())
                .tipo(tipo)
                .valorCashback("CASHBACK".equals(tipo) ? dto.getValorCashback() : null)
                .custoPontos(dto.getCustoPontos())
                .estoque(dto.getEstoque())
                .validade(dto.getValidade())
                .percentualCashback("CASHBACK".equals(tipo) ? dto.getPercentualCashback() : null)
                .promocional(Boolean.TRUE.equals(dto.getPromocional()))
                .inicioValidade(Boolean.TRUE.equals(dto.getPromocional()) ? dto.getInicioValidade() : null)
                .empresaPortalId(dto.getEmpresaId())
                .ativa(true)
                .build();

        return repositorioOferta.save(nova);
    }

    /** Ofertas da própria empresa, com a quantidade de benefícios resgatados e utilizados (US04). */
    @Transactional(readOnly = true)
    public List<Oferta> listarOfertasPorEmpresa(Long empresaId) {
        if (empresaId == null) {
            return repositorioOferta.findAll();
        }
        // As ofertas são carregadas antes: assim vêm como objetos completos, e não como proxies dos resgates.
        List<Oferta> ofertas = repositorioOferta.findAll().stream()
                .filter(o -> empresaId.equals(o.getEmpresaPortalId()))
                .toList();
        List<Resgate> resgates = repositorioResgate.findAll();
        return ofertas.stream()
                .peek(o -> {
                    List<Resgate> daOferta = resgates.stream()
                            .filter(r -> r.getOferta().getId().equals(o.getId()))
                            .toList();
                    o.setQuantidadeResgatada((long) daOferta.size());
                    o.setQuantidadeUtilizada(daOferta.stream()
                            .filter(r -> "UTILIZADO".equalsIgnoreCase(r.getSituacao()))
                            .count());
                })
                .collect(Collectors.toList());
    }

    /**
     * Edita uma oferta da própria empresa. O estoque é alterado apenas pela reposição.
     * Depois do primeiro resgate, o que o cidadão já contratou não muda: tipo, custo,
     * valor do cashback e condições ficam travados, e a validade só pode ser estendida.
     */
    @Transactional
    public Oferta editarOferta(Long empresaId, Long ofertaId, NovaOfertaDTO dto) {
        Oferta oferta = repositorioOferta.findById(ofertaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Oferta não encontrada: " + ofertaId));
        if (empresaId == null || !empresaId.equals(oferta.getEmpresaPortalId())) {
            throw new org.springframework.security.access.AccessDeniedException("Oferta de outra empresa.");
        }
        if (dto == null || dto.getTitulo() == null || dto.getTitulo().trim().isEmpty()) {
            throw new IllegalArgumentException("Título da oferta é obrigatório.");
        }
        validarCusto(dto.getCustoPontos());
        validarDetalhesDaOferta(dto);

        String tipo = "CASHBACK".equalsIgnoreCase(dto.getTipo()) ? "CASHBACK" : "CUPOM";
        BigDecimal valor = "CASHBACK".equals(tipo) ? dto.getValorCashback() : null;
        BigDecimal percentual = "CASHBACK".equals(tipo) ? dto.getPercentualCashback() : null;

        boolean jaResgatada = repositorioResgate.findAll().stream()
                .anyMatch(r -> r.getOferta().getId().equals(oferta.getId()));
        if (jaResgatada) {
            boolean mudouContrato = !tipo.equalsIgnoreCase(oferta.getTipo())
                    || !dto.getCustoPontos().equals(oferta.getCustoPontos())
                    || mudou(valor, oferta.getValorCashback())
                    || mudou(percentual, oferta.getPercentualCashback())
                    || !textoOuVazio(dto.getCondicoes()).equals(textoOuVazio(oferta.getCondicoes()));
            if (mudouContrato) {
                throw new IllegalArgumentException(
                        "Esta oferta já foi resgatada: tipo, custo, cashback e condições não podem mudar.");
            }
            if (oferta.getValidade() != null && dto.getValidade().isBefore(oferta.getValidade())) {
                throw new IllegalArgumentException("Esta oferta já foi resgatada: a validade só pode ser estendida.");
            }
        }

        oferta.setTitulo(dto.getTitulo().trim());
        oferta.setDescricao(dto.getDescricao());
        oferta.setCondicoes(dto.getCondicoes());
        oferta.setTipo(tipo);
        oferta.setValorCashback(valor);
        oferta.setPercentualCashback(percentual);
        oferta.setCustoPontos(dto.getCustoPontos());
        oferta.setValidade(dto.getValidade());
        oferta.setPromocional(Boolean.TRUE.equals(dto.getPromocional()));
        oferta.setInicioValidade(Boolean.TRUE.equals(dto.getPromocional()) ? dto.getInicioValidade() : null);
        return repositorioOferta.save(oferta);
    }

    private static boolean mudou(BigDecimal novo, BigDecimal atual) {
        if (novo == null || atual == null) {
            return novo != atual;
        }
        return novo.compareTo(atual) != 0;
    }

    private static String textoOuVazio(String texto) {
        return texto == null ? "" : texto.trim();
    }

    private void validarCusto(Integer custo) {
        if (custo == null || custo < CUSTO_MINIMO_PONTOS || custo > CUSTO_MAXIMO_PONTOS
                || custo % CUSTO_MINIMO_PONTOS != 0) {
            throw new IllegalArgumentException(
                    "O custo deve ficar entre 50 e 100.000 pontos, em múltiplos de 50.");
        }
    }

    /** Ativa ou desativa uma oferta da própria empresa. */
    @Transactional
    public Oferta alterarAtivacao(Long empresaId, Long ofertaId, boolean ativa) {
        Oferta oferta = repositorioOferta.findById(ofertaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Oferta não encontrada: " + ofertaId));
        if (empresaId == null || !empresaId.equals(oferta.getEmpresaPortalId())) {
            throw new org.springframework.security.access.AccessDeniedException("Oferta de outra empresa.");
        }
        oferta.setAtiva(ativa);
        return repositorioOferta.save(oferta);
    }

    /** Soma unidades ao estoque de uma oferta da própria empresa. */
    @Transactional
    public Oferta reporEstoque(Long empresaId, Long ofertaId, Integer quantidade) {
        validarQuantidade(quantidade);
        Oferta oferta = repositorioOferta.findById(ofertaId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Oferta não encontrada: " + ofertaId));
        if (empresaId == null || !empresaId.equals(oferta.getEmpresaPortalId())) {
            throw new org.springframework.security.access.AccessDeniedException("Oferta de outra empresa.");
        }
        validarQuantidade(oferta.getEstoque() + quantidade);
        oferta.setEstoque(oferta.getEstoque() + quantidade);
        return repositorioOferta.save(oferta);
    }

    private void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade < 1 || quantidade > ESTOQUE_MAXIMO) {
            throw new IllegalArgumentException("O estoque deve ficar entre 1 e " + ESTOQUE_MAXIMO + " unidades.");
        }
    }

    private void validarTamanho(String texto, String campo) {
        com.mandabaa.comum.Validacoes.exigirTamanho(texto, campo);
    }

    /** Campos exigidos pela US04: descrição, validade, cashback com valor ou percentual e período da promoção. */
    private void validarDetalhesDaOferta(NovaOfertaDTO dto) {
        if (dto.getDescricao() == null || dto.getDescricao().isBlank()) {
            throw new IllegalArgumentException("Descrição da oferta é obrigatória.");
        }
        if (dto.getValidade() == null || dto.getValidade().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Informe uma validade a partir de hoje.");
        }
        if (dto.getValidade().isAfter(LocalDate.now().plusYears(VALIDADE_MAXIMA_ANOS))) {
            throw new IllegalArgumentException("A validade deve ser de no máximo " + VALIDADE_MAXIMA_ANOS + " anos.");
        }
        validarTamanho(dto.getTitulo(), "O título");
        validarTamanho(dto.getDescricao(), "A descrição");
        validarTamanho(dto.getCondicoes(), "O campo de condições");
        if (dto.getTipo() != null && !dto.getTipo().equalsIgnoreCase("CUPOM")
                && !dto.getTipo().equalsIgnoreCase("CASHBACK")) {
            throw new IllegalArgumentException("Tipo de oferta inválido. Use CUPOM ou CASHBACK.");
        }
        if ("CASHBACK".equalsIgnoreCase(dto.getTipo())) {
            BigDecimal valor = dto.getValorCashback();
            BigDecimal percentual = dto.getPercentualCashback();
            if ((valor == null) == (percentual == null)) {
                throw new IllegalArgumentException("Para cashback, informe o valor em reais ou o percentual, apenas um.");
            }
            if (valor != null && valor.signum() <= 0) {
                throw new IllegalArgumentException("O valor do cashback deve ser maior que zero.");
            }
            if (valor != null) {
                BigDecimal oficial = REAIS_POR_PONTO.multiply(BigDecimal.valueOf(dto.getCustoPontos()));
                if (valor.compareTo(oficial) != 0) {
                    throw new IllegalArgumentException("Pela regra oficial (100 pontos = R$ 2,00), "
                            + dto.getCustoPontos() + " pontos valem R$ "
                            + oficial.setScale(2).toPlainString().replace('.', ',') + ".");
                }
            }
            if (percentual != null
                    && (percentual.signum() <= 0 || percentual.compareTo(BigDecimal.valueOf(100)) > 0)) {
                throw new IllegalArgumentException("O percentual do cashback deve ficar acima de 0 e até 100%.");
            }
        }
        if (Boolean.TRUE.equals(dto.getPromocional())
                && (dto.getInicioValidade() == null || dto.getInicioValidade().isAfter(dto.getValidade()))) {
            throw new IllegalArgumentException("Promoção exige uma data de início anterior à validade.");
        }
    }

    /**
     * Usado só em totais e certificados: ofertas sem dono definido (dados antigos) são atribuídas pelo nome.
     * O controle de acesso nunca usa o nome.
     */
    private boolean pertenceNosRelatorios(Oferta oferta, Empresa empresa) {
        if (oferta.getEmpresaPortalId() != null) {
            return oferta.getEmpresaPortalId().equals(empresa.getId());
        }
        return oferta.getParceiro().equalsIgnoreCase(empresa.getNomeFantasia());
    }

    /* ================================================================
       5. VALIDADOR DE CUPOM NO CAIXA (PDV)
       ================================================================ */
    @Transactional
    public RespostaValidacaoCupomDTO validarCupom(ValidacaoCupomDTO dto) {
        return validarCupom(dto, null);
    }

    /** Dá baixa em um cupom. Com {@code empresaId}, só aceita cupons das ofertas daquela empresa. */
    @Transactional
    public RespostaValidacaoCupomDTO validarCupom(ValidacaoCupomDTO dto, Long empresaId) {
        if (dto == null || dto.getCodigoComprovante() == null || dto.getCodigoComprovante().trim().isEmpty()) {
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .mensagem("Código do comprovante não informado.")
                    .build();
        }

        String codigoLimpo = dto.getCodigoComprovante().replaceAll("\\s", "").toUpperCase();
        Optional<Resgate> resgateOpt = repositorioResgate.findByCodigoComprovante(codigoLimpo);

        if (resgateOpt.isEmpty()) {
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .codigoComprovante(codigoLimpo)
                    .mensagem("Cupom não encontrado no sistema Mandabaa.")
                    .build();
        }

        Resgate resgate = resgateOpt.get();
        String situacaoAnterior = resgate.getSituacao();

        if (empresaId != null && !empresaId.equals(resgate.getOferta().getEmpresaPortalId())) {
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .codigoComprovante(codigoLimpo)
                    .mensagem("Este cupom não é de uma oferta da sua empresa.")
                    .build();
        }

        if (!"CUPOM".equalsIgnoreCase(resgate.getTipo())) {
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .codigoComprovante(codigoLimpo)
                    .mensagem("Este código é de um cashback. Confirme o pagamento na lista de cashbacks pendentes.")
                    .build();
        }

        if ("UTILIZADO".equalsIgnoreCase(situacaoAnterior)) {
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .codigoComprovante(codigoLimpo)
                    .tituloOferta(resgate.getOferta().getTitulo())
                    .parceiro(resgate.getOferta().getParceiro())
                    .situacaoAnterior("UTILIZADO")
                    .mensagem("Este cupom já foi utilizado anteriormente no caixa.")
                    .build();
        }

        if ("EXPIRADO".equalsIgnoreCase(situacaoAnterior)
                || (resgate.getOferta().getValidade() != null
                && resgate.getOferta().getValidade().isBefore(LocalDate.now()))) {
            if (!"EXPIRADO".equalsIgnoreCase(situacaoAnterior)) {
                resgate.setSituacao("EXPIRADO");
                repositorioResgate.save(resgate);
            }
            return RespostaValidacaoCupomDTO.builder()
                    .valido(false)
                    .codigoComprovante(codigoLimpo)
                    .tituloOferta(resgate.getOferta().getTitulo())
                    .parceiro(resgate.getOferta().getParceiro())
                    .situacaoAnterior(situacaoAnterior)
                    .situacaoAtual("EXPIRADO")
                    .mensagem("Este cupom está expirado.")
                    .build();
        }

        // Dá baixa no cupom
        resgate.setSituacao("UTILIZADO");
        repositorioResgate.save(resgate);

        return RespostaValidacaoCupomDTO.builder()
                .valido(true)
                .mensagem("Cupom validado com sucesso! Desconto aplicado.")
                .codigoComprovante(codigoLimpo)
                .tituloOferta(resgate.getOferta().getTitulo())
                .parceiro(resgate.getOferta().getParceiro())
                .tipo(resgate.getTipo())
                .pontosDescontados(resgate.getPontosDescontados())
                .situacaoAnterior(situacaoAnterior)
                .situacaoAtual("UTILIZADO")
                .dataValidacao(LocalDateTime.now())
                .build();
    }

    /* ================================================================
       6. LOTES DE PET PARA RETIRADA
       ================================================================ */
    @Transactional
    public LoteColetaDTO solicitarLote(SolicitacaoLoteDTO dto) {
        if (dto == null) {
            throw new IllegalArgumentException("Dados da solicitação não informados.");
        }
        if (dto.getPesoKg() == null || !(dto.getPesoKg() > 0 && dto.getPesoKg() <= PESO_MAXIMO_LOTE_KG)) {
            throw new IllegalArgumentException("O peso do lote deve ficar acima de 0 e até 10.000 kg.");
        }
        if (dto.getDataPrevista() != null && dto.getDataPrevista().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("A data prevista não pode estar no passado.");
        }
        if (dto.getTransportadora() != null && dto.getTransportadora().isBlank()) {
            throw new IllegalArgumentException("Informe a transportadora.");
        }
        validarTamanho(dto.getTransportadora(), "O nome da transportadora");
        validarPontoDeColeta(dto.getPontoColeta());

        String nomeEmpresa = dto.getEmpresaNome() != null ? dto.getEmpresaNome().trim() : "Recicladora Parceira";
        if (dto.getEmpresaId() != null) {
            nomeEmpresa = repositorioEmpresa.findById(dto.getEmpresaId())
                    .map(Empresa::getNomeFantasia)
                    .orElse(nomeEmpresa);
        }

        OrdemColetaLote ordem = OrdemColetaLote.builder()
                .empresaId(dto.getEmpresaId())
                .empresaNome(nomeEmpresa)
                .pontoColeta(dto.getPontoColeta() != null ? dto.getPontoColeta().trim() : "Ponto Central")
                .pesoKg(dto.getPesoKg())
                .dataSolicitacao(LocalDate.now())
                .dataPrevista(dto.getDataPrevista() != null ? dto.getDataPrevista() : LocalDate.now().plusDays(3))
                .transportadora(dto.getTransportadora() != null ? dto.getTransportadora().trim() : "Transportadora Própria")
                .status(LOTE_SOLICITADO)
                .build();

        ordem = repositorioOrdemColetaLote.save(ordem);

        return converterLote(ordem);
    }

    @Transactional(readOnly = true)
    public List<LoteColetaDTO> listarLotes(Long empresaId) {
        return repositorioOrdemColetaLote.findAllByOrderByDataSolicitacaoDesc().stream()
                .filter(o -> empresaId == null || empresaId.equals(o.getEmpresaId()))
                .map(this::converterLote)
                .collect(Collectors.toList());
    }

    /** A empresa declara que retirou o lote. Só a partir daí ele entra no relatório ESG. */
    @Transactional
    public LoteColetaDTO confirmarRetirada(Long empresaId, Long loteId) {
        OrdemColetaLote ordem = repositorioOrdemColetaLote.findById(loteId)
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Lote não encontrado: " + loteId));
        if (empresaId == null || !empresaId.equals(ordem.getEmpresaId())) {
            throw new org.springframework.security.access.AccessDeniedException("Lote de outra empresa.");
        }
        if (!LOTE_SOLICITADO.equals(ordem.getStatus())) {
            throw new IllegalArgumentException("A retirada deste lote já foi confirmada.");
        }
        if (ordem.getDataPrevista() != null && ordem.getDataPrevista().isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("A retirada só pode ser confirmada a partir da data prevista.");
        }
        ordem.setStatus(LOTE_RETIRADO);
        return converterLote(repositorioOrdemColetaLote.save(ordem));
    }

    /** Pontos onde é possível agendar retirada: apenas os verificados. */
    @Transactional(readOnly = true)
    public List<String> listarPontosParaLote() {
        return repositorioPontoColeta.findAll().stream()
                .filter(p -> Boolean.TRUE.equals(p.getVerificado()))
                .map(p -> p.getNome())
                .sorted()
                .toList();
    }

    /** Recusa pontos inexistentes ou não verificados. Sem pontos cadastrados não há com o que comparar. */
    private void validarPontoDeColeta(String nome) {
        if (nome == null) {
            return;
        }
        var pontos = repositorioPontoColeta.findAll();
        if (pontos.isEmpty()) {
            return;
        }
        var ponto = pontos.stream()
                .filter(p -> p.getNome().equalsIgnoreCase(nome.trim()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Ponto de coleta não encontrado."));
        if (!Boolean.TRUE.equals(ponto.getVerificado())) {
            throw new IllegalArgumentException("Só é possível agendar retirada em pontos de coleta verificados.");
        }
    }

    private LoteColetaDTO converterLote(OrdemColetaLote o) {
        return LoteColetaDTO.builder()
                .id(o.getId())
                .empresaNome(o.getEmpresaNome())
                .pontoColeta(o.getPontoColeta())
                .pesoKg(o.getPesoKg())
                .dataSolicitacao(o.getDataSolicitacao())
                .dataPrevista(o.getDataPrevista())
                .transportadora(o.getTransportadora())
                .status(o.getStatus())
                .build();
    }
}
