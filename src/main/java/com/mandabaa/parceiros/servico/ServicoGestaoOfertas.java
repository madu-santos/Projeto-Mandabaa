package com.mandabaa.parceiros.servico;

import com.mandabaa.parceiros.dto.CadastroEmpresaDTO;
import com.mandabaa.parceiros.dto.OfertaCadastroDTO;
import com.mandabaa.parceiros.entidade.EmpresaParceira;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.parceiros.repositorio.RepositorioEmpresaParceira;
import com.mandabaa.parceiros.repositorio.RepositorioOferta;
import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.carteira.repositorio.RepositorioResgate;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class ServicoGestaoOfertas {

    private final RepositorioEmpresaParceira empresas;
    private final RepositorioOferta ofertas;
    private final RepositorioResgate resgates;

    @Transactional
    public EmpresaParceira cadastrarEmpresa(CadastroEmpresaDTO dto) {
        if (empresas.existsByEmailIgnoreCase(dto.getEmail()))
            throw new IllegalArgumentException(
                    "Já existe uma empresa cadastrada com este e-mail."
            );

        if (dto.getCnpj() != null && !dto.getCnpj().isBlank()
                && empresas.existsByCnpj(dto.getCnpj()))
            throw new IllegalArgumentException(
                    "Já existe uma empresa cadastrada com este CNPJ."
            );

        return empresas.save(
                EmpresaParceira.builder()
                        .nome(dto.getNome().trim())
                        .email(dto.getEmail().trim().toLowerCase())
                        .cnpj(dto.getCnpj())
                        .build()
        );
    }

    @Transactional
    public Oferta cadastrarOferta(Long empresaId, OfertaCadastroDTO dto) {
        EmpresaParceira empresa = buscarEmpresa(empresaId);
        validar(dto);

        return ofertas.save(
                criarOuAtualizar(new Oferta(), empresa, dto)
        );
    }

    @Transactional
    public Oferta atualizarOferta(
            Long empresaId, Long ofertaId, OfertaCadastroDTO dto) {

        EmpresaParceira empresa = buscarEmpresa(empresaId);

        Oferta oferta = ofertas.findByIdAndEmpresaId(
                ofertaId, empresaId
        ).orElseThrow(() ->
                new IllegalArgumentException(
                        "Oferta não encontrada para esta empresa."
                )
        );

        validar(dto);

        return ofertas.save(
                criarOuAtualizar(oferta, empresa, dto)
        );
    }

    @Transactional
    public Oferta alterarAtivacao(
            Long empresaId, Long ofertaId, boolean ativa) {

        buscarEmpresa(empresaId);

        Oferta oferta = ofertas.findByIdAndEmpresaId(
                ofertaId, empresaId
        ).orElseThrow(() ->
                new IllegalArgumentException(
                        "Oferta não encontrada para esta empresa."
                )
        );

        oferta.setAtiva(ativa);

        return ofertas.save(oferta);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listarOfertasDaEmpresa(Long empresaId) {
        buscarEmpresa(empresaId);

        return ofertas.findByEmpresaIdOrderByIdDesc(empresaId)
                .stream()
                .map(o -> {
                    Map<String, Object> item = new LinkedHashMap<>();

                    item.put("oferta", o);
                    item.put("quantidadeResgatada",
                            ofertas.contarResgates(o.getId()));
                    item.put("quantidadeUtilizada",
                            ofertas.contarUtilizados(o.getId()));

                    item.put("resgates",
                            resgates.findByOfertaIdOrderByCriadoEmDesc(o.getId())
                                    .stream()
                                    .map(r -> Map.of(
                                            "resgateId", r.getId(),
                                            "codigoComprovante",
                                            r.getCodigoComprovante() == null
                                                    ? "" : r.getCodigoComprovante(),
                                            "situacao", r.getSituacao()
                                    ))
                                    .toList()
                    );

                    return item;
                })
                .toList();
    }

    @Transactional
    public Resgate registrarUtilizacao(
            Long empresaId, Long ofertaId, Long resgateId) {

        buscarEmpresa(empresaId);

        ofertas.findByIdAndEmpresaId(ofertaId, empresaId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Oferta não encontrada para esta empresa."
                        )
                );

        Resgate resgate = resgates.findByIdAndOfertaId(
                resgateId, ofertaId
        ).orElseThrow(() ->
                new IllegalArgumentException(
                        "Resgate não encontrado para esta oferta."
                )
        );

        if (!"CUPOM".equalsIgnoreCase(resgate.getTipo()))
            throw new IllegalArgumentException(
                    "A confirmação de utilização está disponível para cupons. " +
                            "Cashback possui confirmação de pagamento própria."
            );

        if (!"DISPONIVEL".equalsIgnoreCase(resgate.getSituacao()))
            throw new IllegalArgumentException(
                    "Este cupom não está disponível para utilização."
            );

        resgate.setSituacao("UTILIZADO");

        return resgates.save(resgate);
    }

    private Oferta criarOuAtualizar(
            Oferta o, EmpresaParceira empresa, OfertaCadastroDTO d) {

        o.setEmpresa(empresa);
        o.setParceiro(empresa.getNome());
        o.setTitulo(d.getTitulo().trim());
        o.setDescricao(d.getDescricao().trim());
        o.setCondicoes(d.getCondicoes().trim());

        o.setTipo(
                d.getTipo().trim().equalsIgnoreCase("CASHBACK")
                        ? "CASHBACK" : "CUPOM"
        );

        o.setCustoPontos(d.getCustoPontos());
        o.setEstoque(d.getEstoque());
        o.setValidade(d.getValidade());
        o.setInicioValidade(d.getInicioValidade());
        o.setPromocional(Boolean.TRUE.equals(d.getPromocional()));

        o.setValorCashback(
                o.getTipo().equals("CASHBACK")
                        ? d.getValorCashback() : null
        );

        o.setPercentualCashback(
                o.getTipo().equals("CASHBACK")
                        ? d.getPercentualCashback() : null
        );

        o.setAtiva(true);

        return o;
    }

    private void validar(OfertaCadastroDTO d) {

        if (d.getTipo() == null ||
                !(d.getTipo().equalsIgnoreCase("DESCONTO") ||
                        d.getTipo().equalsIgnoreCase("CUPOM") ||
                        d.getTipo().equalsIgnoreCase("CASHBACK"))) {

            throw new IllegalArgumentException(
                    "Tipo de benefício inválido. Escolha DESCONTO ou CASHBACK."
            );
        }

        if (d.getValidade().isBefore(LocalDate.now()))
            throw new IllegalArgumentException(
                    "A validade deve ser hoje ou uma data futura."
            );

        if (Boolean.TRUE.equals(d.getPromocional())
                && d.getInicioValidade() == null)
            throw new IllegalArgumentException(
                    "Informe o início da validade da oferta promocional."
            );

        if (d.getInicioValidade() != null
                && d.getInicioValidade().isAfter(d.getValidade()))
            throw new IllegalArgumentException(
                    "O início da promoção não pode ser posterior à validade final."
            );

        if (d.getTipo().equalsIgnoreCase("CASHBACK")
                && d.getValorCashback() == null
                && d.getPercentualCashback() == null)
            throw new IllegalArgumentException(
                    "Para cashback, informe o valor em reais ou o percentual."
            );

        if (d.getValorCashback() != null
                && d.getValorCashback().signum() <= 0)
            throw new IllegalArgumentException(
                    "O valor do cashback deve ser maior que zero."
            );

        if (d.getPercentualCashback() != null &&
                (d.getPercentualCashback().signum() <= 0 ||
                        d.getPercentualCashback().compareTo(
                                new java.math.BigDecimal("100")
                        ) > 0))
            throw new IllegalArgumentException(
                    "O percentual do cashback deve estar entre 0 e 100."
            );
    }

    private EmpresaParceira buscarEmpresa(Long id) {
        return empresas.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Empresa parceira não encontrada."
                        )
                );
    }
}
