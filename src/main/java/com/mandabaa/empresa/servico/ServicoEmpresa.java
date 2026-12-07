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
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ServicoEmpresa {

    private static final String TIPO_TOKEN_PADRAO = "Bearer";

    private final RepositorioOferta repositorioOferta;
    private final RepositorioResgate repositorioResgate;
    private final RepositorioColeta repositorioColeta;
    private final RepositorioOrdemColetaLote repositorioOrdemColetaLote;
    private final RepositorioEmpresa repositorioEmpresa;
    private final PasswordEncoder passwordEncoder;
    private final ProvedorTokenJwt provedorTokenJwt;

    public ServicoEmpresa(RepositorioOferta repositorioOferta,
                          RepositorioResgate repositorioResgate,
                          RepositorioColeta repositorioColeta,
                          RepositorioOrdemColetaLote repositorioOrdemColetaLote,
                          RepositorioEmpresa repositorioEmpresa,
                          PasswordEncoder passwordEncoder,
                          ProvedorTokenJwt provedorTokenJwt) {
        this.repositorioOferta = repositorioOferta;
        this.repositorioResgate = repositorioResgate;
        this.repositorioColeta = repositorioColeta;
        this.repositorioOrdemColetaLote = repositorioOrdemColetaLote;
        this.repositorioEmpresa = repositorioEmpresa;
        this.passwordEncoder = passwordEncoder;
        this.provedorTokenJwt = provedorTokenJwt;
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
        if (solicitacao.getCnpj() == null || solicitacao.getCnpj().trim().length() < 8) {
            throw new IllegalArgumentException("CNPJ inválido.");
        }
        if (solicitacao.getEmail() == null || !solicitacao.getEmail().contains("@")) {
            throw new IllegalArgumentException("E-mail corporativo inválido.");
        }
        if (solicitacao.getSenha() == null || solicitacao.getSenha().trim().length() < 4) {
            throw new IllegalArgumentException("Senha deve ter pelo menos 4 caracteres.");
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
                .nomeFantasia(solicitacao.getNomeFantasia().trim())
                .razaoSocial(solicitacao.getRazaoSocial() != null ? solicitacao.getRazaoSocial().trim() : solicitacao.getNomeFantasia().trim())
                .cnpj(cnpjLimpo)
                .email(emailLimpo)
                .senha(passwordEncoder.encode(solicitacao.getSenha().trim()))
                .ramoAtuacao(solicitacao.getRamoAtuacao() != null ? solicitacao.getRamoAtuacao().trim() : "Comércio / Varejo")
                .descricao(solicitacao.getDescricao())
                .criadoEm(LocalDate.now())
                .build();

        nova = repositorioEmpresa.save(nova);

        return montarRespostaAuthEmpresa(nova, "Empresa parceira cadastrada com sucesso! Bem-vinda à rede Mandabaa.");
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

            // PET viabilizado pela empresa
            double petViabilizado = calcularPetViabilizadoPorEmpresa(emp.getNomeFantasia());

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

        List<Long> ofertaIds = ofertasEmpresa.stream().map(Oferta::getId).collect(Collectors.toList());

        // 2. Busca resgates vinculados às ofertas dessa empresa
        List<Resgate> resgatesEmpresa = repositorioResgate.findAll().stream()
                .filter(r -> ofertaIds.contains(r.getOferta().getId()))
                .collect(Collectors.toList());

        // PET viabilizado = (soma dos pontos resgatados / 50) + lotes retirados
        double petViaCupons = resgatesEmpresa.stream()
                .mapToInt(r -> r.getPontosDescontados() != null ? r.getPontosDescontados() : 0)
                .sum() / 50.0;

        // Lotes de PET retirados pela empresa (se for recicladora)
        double petViaLotes = repositorioOrdemColetaLote.findAll().stream()
                .filter(l -> l.getEmpresaNome().equalsIgnoreCase(nomeEmpresa))
                .mapToDouble(l -> l.getPesoKg() != null ? l.getPesoKg() : 0.0)
                .sum();

        double totalPetKg = petViaCupons + petViaLotes;

        // Se for uma das empresas iniciais da demo e ainda não teve resgate, atribui baseline inicial de demonstração
        if (totalPetKg == 0.0 && ("Supermercado Verde".equalsIgnoreCase(nomeEmpresa) || "EcoPlast Reciclagem".equalsIgnoreCase(nomeEmpresa))) {
            totalPetKg = 15.5;
        }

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

    private double calcularPetViabilizadoPorEmpresa(String nomeEmpresa) {
        List<Oferta> ofertas = repositorioOferta.findAll().stream()
                .filter(o -> o.getParceiro().equalsIgnoreCase(nomeEmpresa))
                .collect(Collectors.toList());

        List<Long> ids = ofertas.stream().map(Oferta::getId).collect(Collectors.toList());

        double petCupons = repositorioResgate.findAll().stream()
                .filter(r -> ids.contains(r.getOferta().getId()))
                .mapToInt(r -> r.getPontosDescontados() != null ? r.getPontosDescontados() : 0)
                .sum() / 50.0;

        double petLotes = repositorioOrdemColetaLote.findAll().stream()
                .filter(l -> l.getEmpresaNome().equalsIgnoreCase(nomeEmpresa))
                .mapToDouble(l -> l.getPesoKg() != null ? l.getPesoKg() : 0.0)
                .sum();

        double total = petCupons + petLotes;
        return total > 0.0 ? total : 5.0; // baseline demonstrativo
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
        if (dto.getCustoPontos() == null || dto.getCustoPontos() <= 0) {
            throw new IllegalArgumentException("Custo em pontos deve ser maior que zero.");
        }
        if (dto.getEstoque() == null || dto.getEstoque() < 0) {
            throw new IllegalArgumentException("Estoque inicial deve ser zero ou positivo.");
        }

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
                .valorCashback(dto.getValorCashback())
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

    /** Campos exigidos pela US04: descrição, validade, cashback com valor ou percentual e período da promoção. */
    private void validarDetalhesDaOferta(NovaOfertaDTO dto) {
        if (dto.getDescricao() == null || dto.getDescricao().isBlank()) {
            throw new IllegalArgumentException("Descrição da oferta é obrigatória.");
        }
        if (dto.getValidade() == null || dto.getValidade().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Informe uma validade a partir de hoje.");
        }
        if ("CASHBACK".equalsIgnoreCase(dto.getTipo())) {
            boolean temValor = dto.getValorCashback() != null && dto.getValorCashback().signum() > 0;
            boolean temPercentual = dto.getPercentualCashback() != null && dto.getPercentualCashback().signum() > 0
                    && dto.getPercentualCashback().intValue() <= 100;
            if (!temValor && !temPercentual) {
                throw new IllegalArgumentException("Para cashback, informe o valor em reais ou o percentual (até 100%).");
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

        String codigoLimpo = dto.getCodigoComprovante().trim().toUpperCase();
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
        if (dto.getPesoKg() == null || dto.getPesoKg() <= 0) {
            throw new IllegalArgumentException("Peso do lote deve ser maior que zero.");
        }

        String nomeEmpresa = dto.getEmpresaNome() != null ? dto.getEmpresaNome().trim() : "Recicladora Parceira";
        if (dto.getEmpresaId() != null) {
            nomeEmpresa = repositorioEmpresa.findById(dto.getEmpresaId())
                    .map(Empresa::getNomeFantasia)
                    .orElse(nomeEmpresa);
        }

        OrdemColetaLote ordem = OrdemColetaLote.builder()
                .empresaNome(nomeEmpresa)
                .pontoColeta(dto.getPontoColeta() != null ? dto.getPontoColeta().trim() : "Ponto Central")
                .pesoKg(dto.getPesoKg())
                .dataSolicitacao(LocalDate.now())
                .dataPrevista(dto.getDataPrevista() != null ? dto.getDataPrevista() : LocalDate.now().plusDays(3))
                .transportadora(dto.getTransportadora() != null ? dto.getTransportadora().trim() : "Transportadora Própria")
                .status("SOLICITADO")
                .build();

        ordem = repositorioOrdemColetaLote.save(ordem);

        return LoteColetaDTO.builder()
                .id(ordem.getId())
                .empresaNome(ordem.getEmpresaNome())
                .pontoColeta(ordem.getPontoColeta())
                .pesoKg(ordem.getPesoKg())
                .dataSolicitacao(ordem.getDataSolicitacao())
                .dataPrevista(ordem.getDataPrevista())
                .transportadora(ordem.getTransportadora())
                .status(ordem.getStatus())
                .build();
    }

    @Transactional(readOnly = true)
    public List<LoteColetaDTO> listarLotes(Long empresaId) {
        String filtroNome = null;
        if (empresaId != null) {
            filtroNome = repositorioEmpresa.findById(empresaId)
                    .map(Empresa::getNomeFantasia)
                    .orElse(null);
        }
        final String nomeEmpresaFinal = filtroNome;

        return repositorioOrdemColetaLote.findAllByOrderByDataSolicitacaoDesc().stream()
                .filter(o -> nomeEmpresaFinal == null || o.getEmpresaNome().equalsIgnoreCase(nomeEmpresaFinal))
                .map(o -> LoteColetaDTO.builder()
                        .id(o.getId())
                        .empresaNome(o.getEmpresaNome())
                        .pontoColeta(o.getPontoColeta())
                        .pesoKg(o.getPesoKg())
                        .dataSolicitacao(o.getDataSolicitacao())
                        .dataPrevista(o.getDataPrevista())
                        .transportadora(o.getTransportadora())
                        .status(o.getStatus())
                        .build())
                .collect(Collectors.toList());
    }
}
