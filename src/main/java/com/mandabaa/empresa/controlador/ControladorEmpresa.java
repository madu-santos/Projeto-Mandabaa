package com.mandabaa.empresa.controlador;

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
import com.mandabaa.empresa.servico.ServicoEmpresa;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.seguranca.ContextoSeguranca;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
public class ControladorEmpresa {

    private final ServicoEmpresa servicoEmpresa;
    private final com.mandabaa.seguranca.LimitadorTentativasLogin limitador =
            new com.mandabaa.seguranca.LimitadorTentativasLogin();

    public ControladorEmpresa(ServicoEmpresa servicoEmpresa) {
        this.servicoEmpresa = servicoEmpresa;
    }

    /* ================================================================
       AUTENTICAÇÃO DE EMPRESAS PARCEIRAS (Rotas Públicas)
       ================================================================ */
    @PostMapping("/api/empresa/auth/login")
    public ResponseEntity<RespostaAuthEmpresaDTO> login(@RequestBody SolicitacaoLoginEmpresaDTO solicitacao) {
        RespostaAuthEmpresaDTO resposta = limitador.proteger(solicitacao.getLogin(),
                () -> servicoEmpresa.autenticarEmpresa(solicitacao));
        return ResponseEntity.ok(resposta);
    }

    @PostMapping("/api/empresa/auth/cadastro")
    public ResponseEntity<RespostaAuthEmpresaDTO> cadastro(@RequestBody SolicitacaoCadastroEmpresaDTO solicitacao) {
        RespostaAuthEmpresaDTO resposta = servicoEmpresa.cadastrarEmpresa(solicitacao);
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    /* ================================================================
       LISTAGEM PÚBLICA PARA O CIDADÃO
       ================================================================ */
    @GetMapping("/api/empresas")
    public ResponseEntity<List<EmpresaPublicaDTO>> listarEmpresasPublicas() {
        return ResponseEntity.ok(servicoEmpresa.listarEmpresasPublicas());
    }

    /* ================================================================
       OFERTAS & CUPONS DA EMPRESA (Exige Perfil EMPRESA)
       ================================================================ */
    @PostMapping("/api/empresa/ofertas")
    public ResponseEntity<Oferta> cadastrarOferta(@RequestBody NovaOfertaDTO dto) {
        ContextoSeguranca.getUsuarioIdAutenticado().ifPresent(dto::setEmpresaId);
        Oferta criada = servicoEmpresa.cadastrarOferta(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(criada);
    }

    @GetMapping("/api/empresa/ofertas")
    public ResponseEntity<List<Oferta>> listarOfertas(@RequestParam(required = false) Long empresaId) {
        Long idEfetivo = ContextoSeguranca.getUsuarioIdAutenticado().orElse(empresaId);
        return ResponseEntity.ok(servicoEmpresa.listarOfertasPorEmpresa(idEfetivo));
    }

    @org.springframework.web.bind.annotation.PutMapping("/api/empresa/ofertas/{ofertaId}")
    public ResponseEntity<Oferta> editarOferta(
            @org.springframework.web.bind.annotation.PathVariable Long ofertaId, @RequestBody NovaOfertaDTO dto) {
        Long empresaId = ContextoSeguranca.getUsuarioIdAutenticado().orElse(null);
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(
                () -> servicoEmpresa.editarOferta(empresaId, ofertaId, dto)));
    }

    @GetMapping("/api/empresa/lotes/pontos")
    public ResponseEntity<List<String>> listarPontosParaLote() {
        return ResponseEntity.ok(servicoEmpresa.listarPontosParaLote());
    }

    @org.springframework.web.bind.annotation.PatchMapping("/api/empresa/ofertas/{ofertaId}/ativacao")
    public ResponseEntity<Oferta> alterarAtivacao(
            @org.springframework.web.bind.annotation.PathVariable Long ofertaId, @RequestParam boolean ativa) {
        Long empresaId = ContextoSeguranca.getUsuarioIdAutenticado().orElse(null);
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(
                () -> servicoEmpresa.alterarAtivacao(empresaId, ofertaId, ativa)));
    }

    @org.springframework.web.bind.annotation.PatchMapping("/api/empresa/ofertas/{ofertaId}/estoque")
    public ResponseEntity<Oferta> reporEstoque(
            @org.springframework.web.bind.annotation.PathVariable Long ofertaId, @RequestParam Integer quantidade) {
        Long empresaId = ContextoSeguranca.getUsuarioIdAutenticado().orElse(null);
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(
                () -> servicoEmpresa.reporEstoque(empresaId, ofertaId, quantidade)));
    }

    @PostMapping("/api/empresa/cupons/validar")
    public ResponseEntity<RespostaValidacaoCupomDTO> validarCupom(@RequestBody ValidacaoCupomDTO dto) {
        RespostaValidacaoCupomDTO resposta = com.mandabaa.comum.Repeticao.emCasoDeConflito(() -> ContextoSeguranca.getUsuarioIdAutenticado()
                .map(empresaId -> servicoEmpresa.validarCupom(dto, empresaId))
                .orElseGet(() -> servicoEmpresa.validarCupom(dto)));
        return ResponseEntity.ok(resposta);
    }

    /* ================================================================
       CERTIFICADO E RELATÓRIO ESG EXCLUSIVO DA EMPRESA AUTENTICADA
       ================================================================ */
    @GetMapping("/api/empresa/relatorio-esg")
    public ResponseEntity<RelatorioEsgDTO> obterRelatorioEsg(@RequestParam(required = false) Long empresaId) {
        Long idEfetivo = ContextoSeguranca.getUsuarioIdAutenticado().orElse(empresaId);
        RelatorioEsgDTO relatorio = servicoEmpresa.gerarRelatorioEsg(idEfetivo);
        return ResponseEntity.ok(relatorio);
    }

    /* ================================================================
       LOTES DE MATÉRIA-PRIMA (Exige Perfil EMPRESA)
       ================================================================ */
    @PostMapping("/api/empresa/lotes")
    public ResponseEntity<LoteColetaDTO> solicitarLote(@RequestBody SolicitacaoLoteDTO dto) {
        ContextoSeguranca.getUsuarioIdAutenticado().ifPresent(dto::setEmpresaId);
        LoteColetaDTO lote = servicoEmpresa.solicitarLote(dto);
        return ResponseEntity.status(HttpStatus.CREATED).body(lote);
    }

    @org.springframework.web.bind.annotation.PatchMapping("/api/empresa/lotes/{loteId}/retirada")
    public ResponseEntity<LoteColetaDTO> confirmarRetirada(
            @org.springframework.web.bind.annotation.PathVariable Long loteId) {
        Long empresaId = ContextoSeguranca.getUsuarioIdAutenticado().orElse(null);
        return ResponseEntity.ok(servicoEmpresa.confirmarRetirada(empresaId, loteId));
    }

    @GetMapping("/api/empresa/lotes")
    public ResponseEntity<List<LoteColetaDTO>> listarLotes(@RequestParam(required = false) Long empresaId) {
        Long idEfetivo = ContextoSeguranca.getUsuarioIdAutenticado().orElse(empresaId);
        return ResponseEntity.ok(servicoEmpresa.listarLotes(idEfetivo));
    }
}
