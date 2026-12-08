package com.mandabaa.carteira.controlador;

import com.mandabaa.carteira.dto.ItemResgateDTO;
import com.mandabaa.carteira.dto.RespostaResgateDTO;
import com.mandabaa.carteira.dto.SolicitacaoResgateDTO;
import com.mandabaa.carteira.servico.ServicoResgate;
import com.mandabaa.seguranca.ContextoSeguranca;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Controlador REST de Resgate de Benefícios e Cashback (US03).
 * Delega todas as validações e regras de negócio para o ServicoResgate.
 */
@RestController
@RequestMapping("/api/resgates")
@RequiredArgsConstructor
public class ControladorResgate {

    private final ServicoResgate servicoResgate;

    @PostMapping
    public ResponseEntity<RespostaResgateDTO> solicitarResgate(@RequestBody SolicitacaoResgateDTO solicitacao) {
        ContextoSeguranca.exigirProprioUsuario(solicitacao.getUsuarioId());
        RespostaResgateDTO resposta = com.mandabaa.comum.Repeticao.emCasoDeConflito(() -> servicoResgate.realizarResgate(solicitacao));
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @GetMapping("/usuario/{usuarioId}")
    public ResponseEntity<List<ItemResgateDTO>> listarMeusResgates(@PathVariable Long usuarioId) {
        ContextoSeguranca.exigirProprioUsuario(usuarioId);
        List<ItemResgateDTO> resgates = com.mandabaa.comum.Repeticao.emCasoDeConflito(() -> servicoResgate.listarResgatesDoUsuario(usuarioId));
        return ResponseEntity.ok(resgates);
    }

    @GetMapping("/cashback/pendentes")
    public ResponseEntity<List<ItemResgateDTO>> listarCashbacksPendentes() {
        return ResponseEntity.ok(ContextoSeguranca.getUsuarioIdAutenticado()
                .map(servicoResgate::listarCashbacksPendentes)
                .orElseGet(servicoResgate::listarCashbacksPendentes));
    }

    /** A empresa só pode alterar resgates das próprias ofertas. */
    private void exigirResgateDaEmpresa(Long resgateId) {
        ContextoSeguranca.getUsuarioIdAutenticado()
                .ifPresent(empresaId -> servicoResgate.exigirOfertaDaEmpresa(resgateId, empresaId));
    }

    @PatchMapping("/{resgateId}/situacao")
    public ResponseEntity<ItemResgateDTO> atualizarSituacao(
            @PathVariable Long resgateId,
            @RequestBody Map<String, String> corpo) {
        exigirResgateDaEmpresa(resgateId);
        String situacao = corpo != null ? corpo.get("situacao") : null;
        if (ServicoResgate.SITUACAO_EXPIRADO.equalsIgnoreCase(situacao == null ? null : situacao.trim())
                && ContextoSeguranca.getUsuarioIdAutenticado().isPresent()) {
            servicoResgate.exigirOfertaVencida(resgateId);
        }
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(() -> servicoResgate.atualizarSituacao(resgateId, situacao)));
    }

    @PatchMapping("/{resgateId}/utilizar")
    public ResponseEntity<ItemResgateDTO> marcarCupomUtilizado(@PathVariable Long resgateId) {
        exigirResgateDaEmpresa(resgateId);
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(
                () -> servicoResgate.atualizarSituacao(resgateId, ServicoResgate.SITUACAO_UTILIZADO)));
    }

    @PatchMapping("/{resgateId}/confirmar-pagamento")
    public ResponseEntity<ItemResgateDTO> confirmarPagamentoCashback(@PathVariable Long resgateId) {
        exigirResgateDaEmpresa(resgateId);
        return ResponseEntity.ok(com.mandabaa.comum.Repeticao.emCasoDeConflito(
                () -> servicoResgate.atualizarSituacao(resgateId, ServicoResgate.SITUACAO_PAGAMENTO_CONFIRMADO)));
    }
}
