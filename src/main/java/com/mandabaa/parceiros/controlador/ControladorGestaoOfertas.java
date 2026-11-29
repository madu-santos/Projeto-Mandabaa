package com.mandabaa.parceiros.controlador;

import com.mandabaa.parceiros.dto.CadastroEmpresaDTO;
import com.mandabaa.parceiros.dto.OfertaCadastroDTO;
import com.mandabaa.parceiros.entidade.EmpresaParceira;
import com.mandabaa.parceiros.entidade.Oferta;
import com.mandabaa.carteira.entidade.Resgate;
import com.mandabaa.parceiros.servico.ServicoGestaoOfertas;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ControladorGestaoOfertas {

    private final ServicoGestaoOfertas servico;

    @PostMapping("/empresas")
    public ResponseEntity<Map<String, Object>> cadastrarEmpresa(
            @Valid @RequestBody CadastroEmpresaDTO dto) {

        EmpresaParceira empresa = servico.cadastrarEmpresa(dto);

        Map<String, Object> resposta = new LinkedHashMap<>();

        resposta.put("id", empresa.getId());
        resposta.put("nome", empresa.getNome());
        resposta.put("email", empresa.getEmail());

        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    @PostMapping("/empresas/{empresaId}/ofertas")
    public ResponseEntity<Oferta> cadastrarOferta(
            @PathVariable Long empresaId,
            @Valid @RequestBody OfertaCadastroDTO dto) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(servico.cadastrarOferta(empresaId, dto));
    }

    @GetMapping("/empresas/{empresaId}/ofertas")
    public ResponseEntity<?> listarOfertasDaEmpresa(
            @PathVariable Long empresaId) {

        return ResponseEntity.ok(
                servico.listarOfertasDaEmpresa(empresaId)
        );
    }

    @PutMapping("/empresas/{empresaId}/ofertas/{ofertaId}")
    public ResponseEntity<Oferta> atualizarOferta(
            @PathVariable Long empresaId,
            @PathVariable Long ofertaId,
            @Valid @RequestBody OfertaCadastroDTO dto) {

        return ResponseEntity.ok(
                servico.atualizarOferta(empresaId, ofertaId, dto)
        );
    }

    @PatchMapping(
            "/empresas/{empresaId}/ofertas/{ofertaId}/ativacao"
    )
    public ResponseEntity<Oferta> alterarAtivacao(
            @PathVariable Long empresaId,
            @PathVariable Long ofertaId,
            @RequestParam boolean ativa) {

        return ResponseEntity.ok(
                servico.alterarAtivacao(empresaId, ofertaId, ativa)
        );
    }

    @PatchMapping(
            "/empresas/{empresaId}/ofertas/{ofertaId}/resgates/{resgateId}/utilizacao"
    )
    public ResponseEntity<Map<String, Object>> registrarUtilizacao(
            @PathVariable Long empresaId,
            @PathVariable Long ofertaId,
            @PathVariable Long resgateId) {

        Resgate resgate = servico.registrarUtilizacao(
                empresaId, ofertaId, resgateId
        );

        Map<String, Object> resposta = new LinkedHashMap<>();

        resposta.put("resgateId", resgate.getId());
        resposta.put("situacao", resgate.getSituacao());

        return ResponseEntity.ok(resposta);
    }
}
