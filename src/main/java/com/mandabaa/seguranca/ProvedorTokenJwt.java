package com.mandabaa.seguranca;

import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

/**
 * Provedor de geração, validação e extração de dados de tokens JWT (Sprint 6 - Pessoa 3).
 */
@Component
public class ProvedorTokenJwt {

    public static final String CLAIM_ID = "id";
    public static final String CLAIM_NOME = "nome";
    public static final String CLAIM_CPF = "cpf";
    public static final String CLAIM_PERFIL = "perfil";

    private final SecretKey chaveAssinatura;
    private final long duracaoHoras;

    public ProvedorTokenJwt(
            @Value("${mandabaa.jwt.segredo:}") String segredo,
            @Value("${mandabaa.jwt.duracao-horas:24}") long duracaoHoras) {
        // Sem segredo configurado, sorteia um a cada inicialização: nenhuma chave fica no código-fonte.
        // Um segredo configurado precisa ter pelo menos 256 bits (32 bytes).
        byte[] segredoBytes = segredo.isBlank() ? sortearSegredo() : segredo.getBytes(StandardCharsets.UTF_8);
        this.chaveAssinatura = Keys.hmacShaKeyFor(segredoBytes);
        this.duracaoHoras = duracaoHoras;
    }

    private static byte[] sortearSegredo() {
        byte[] bytes = new byte[64];
        new java.security.SecureRandom().nextBytes(bytes);
        return bytes;
    }

    /** Gera um token JWT assinado contendo os dados e permissões do usuário. */
    public String gerarToken(Usuario usuario) {
        Instant agora = Instant.now();
        Instant expiracao = agora.plus(duracaoHoras, ChronoUnit.HOURS);

        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim(CLAIM_ID, usuario.getId())
                .claim(CLAIM_NOME, usuario.getNome())
                .claim(CLAIM_CPF, usuario.getCpf())
                .claim(CLAIM_PERFIL, usuario.getPerfil().name())
                .issuedAt(Date.from(agora))
                .expiration(Date.from(expiracao))
                .signWith(chaveAssinatura)
                .compact();
    }

    /** Valida se o token é autêntico, não adulterado e ainda não expirou. */
    public boolean validarToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        try {
            Jwts.parser()
                    .verifyWith(chaveAssinatura)
                    .build()
                    .parseSignedClaims(token.trim());
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    /** Extrai os dados do usuário autenticado a partir dos claims do token. */
    public UsuarioAutenticado extrairUsuario(String token) {
        Claims claims = extrairClaims(token);

        Long id = extrairId(claims);
        String email = claims.getSubject();
        String nome = claims.get(CLAIM_NOME, String.class);
        String perfilStr = claims.get(CLAIM_PERFIL, String.class);
        Perfil perfil = perfilStr != null ? Perfil.valueOf(perfilStr) : Perfil.USUARIO;

        return UsuarioAutenticado.builder()
                .id(id)
                .email(email)
                .nome(nome)
                .perfil(perfil)
                .build();
    }

    private Long extrairId(Claims claims) {
        Long id = claims.get(CLAIM_ID, Long.class);
        if (id == null) {
            Number num = claims.get(CLAIM_ID, Number.class);
            return num != null ? num.longValue() : null;
        }
        return id;
    }

    private Claims extrairClaims(String token) {
        return Jwts.parser()
                .verifyWith(chaveAssinatura)
                .build()
                .parseSignedClaims(token.trim())
                .getPayload();
    }
}
