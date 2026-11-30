package com.mandabaa.seguranca;

import com.mandabaa.usuarios.dto.RespostaAuthDTO;
import com.mandabaa.usuarios.dto.SolicitacaoCadastroDTO;
import com.mandabaa.usuarios.dto.SolicitacaoLoginDTO;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import com.mandabaa.usuarios.servico.ServicoAutenticacao;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TDD Fase RED — Segurança e Criptografia de Senhas (BCrypt).
 * Pessoa 3 — Sprint 6.
 */
@ExtendWith(MockitoExtension.class)
class SegurancaSenhaTest {

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ProvedorTokenJwt provedorTokenJwt;

    @InjectMocks
    private ServicoAutenticacao servicoAutenticacao;

    @Test
    @DisplayName("Segurança - Deve armazenar senha cadastrada com hash BCrypt e NUNCA em texto puro")
    void deveArmazenarSenhaComHashBCryptENuncaEmTextoPuro() {
        // GIVEN: dados de cadastro de um novo reciclador informando senha em texto puro
        String senhaTextoPuro = "senhaSecreta123";
        String hashBCryptGerado = "$2a$10$e8R6.O9gKk8jI4iB4QO9p.fEevC9aL8j4zR/mP51uG9O6/d8jO4Q.";

        SolicitacaoCadastroDTO solicitacao = new SolicitacaoCadastroDTO(
                "Carlos Oliveira",
                "carlos@mandabaa.com",
                "12345678901",
                senhaTextoPuro
        );

        when(repositorioUsuario.existsByEmail("carlos@mandabaa.com")).thenReturn(false);
        when(repositorioUsuario.existsByCpf("12345678901")).thenReturn(false);
        when(passwordEncoder.encode(senhaTextoPuro)).thenReturn(hashBCryptGerado);
        when(repositorioUsuario.save(any(Usuario.class))).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            u.setId(10L);
            return u;
        });

        // WHEN: a operação de cadastro é executada pelo serviço de autenticação
        RespostaAuthDTO resposta = servicoAutenticacao.cadastrar(solicitacao);

        // THEN: a entidade persistida deve conter o hash BCrypt e NUNCA a senha em texto plano
        ArgumentCaptor<Usuario> usuarioCaptor = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorioUsuario).save(usuarioCaptor.capture());
        Usuario usuarioSalvo = usuarioCaptor.getValue();

        assertNotNull(resposta);
        assertNotNull(usuarioSalvo.getSenha());
        assertNotEquals(senhaTextoPuro, usuarioSalvo.getSenha(), "A senha nunca pode ser persistida em texto puro!");
        assertTrue(usuarioSalvo.getSenha().startsWith("$2a$") || usuarioSalvo.getSenha().startsWith("$2b$"),
                "A senha deve ser armazenada com padrão de hash BCrypt!");
        verify(passwordEncoder).encode(senhaTextoPuro);
    }

    @Test
    @DisplayName("Segurança - Deve validar login com sucesso quando a senha informada corresponder ao hash BCrypt")
    void deveValidarLoginComSenhaCorretaUtilizandoBCrypt() {
        // GIVEN: um usuário já existente no banco de dados com sua senha protegida por hash BCrypt
        String login = "alex@mandabaa.com";
        String senhaCorreta = "123456";
        String hashNoBanco = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

        Usuario usuarioExistente = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email(login)
                .senha(hashNoBanco)
                .saldoPontos(1250)
                .build();

        when(repositorioUsuario.findByEmail(login)).thenReturn(Optional.of(usuarioExistente));
        when(passwordEncoder.matches(senhaCorreta, hashNoBanco)).thenReturn(true);

        // WHEN: o usuário tenta autenticar fornecendo sua senha correta
        RespostaAuthDTO resposta = servicoAutenticacao.autenticar(new SolicitacaoLoginDTO(login, senhaCorreta));

        // THEN: a autenticação deve ser validada com sucesso através do encoder
        assertNotNull(resposta);
        assertEquals(1L, resposta.getUsuarioId());
        assertEquals("Alex Silva", resposta.getNome());
        verify(passwordEncoder).matches(senhaCorreta, hashNoBanco);
    }

    @Test
    @DisplayName("Segurança - Deve rejeitar login e lançar exceção quando a senha informada for incorreta")
    void deveRejeitarLoginComSenhaIncorreta() {
        // GIVEN: um usuário existente com hash BCrypt no banco e uma tentativa de login com senha errada
        String login = "alex@mandabaa.com";
        String senhaIncorreta = "senhaErrada999";
        String hashNoBanco = "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy";

        Usuario usuarioExistente = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email(login)
                .senha(hashNoBanco)
                .saldoPontos(1250)
                .build();

        when(repositorioUsuario.findByEmail(login)).thenReturn(Optional.of(usuarioExistente));
        when(passwordEncoder.matches(senhaIncorreta, hashNoBanco)).thenReturn(false);

        // WHEN & THEN: a tentativa de autenticação deve ser recusada lançando IllegalArgumentException
        IllegalArgumentException excecao = assertThrows(
                IllegalArgumentException.class,
                () -> servicoAutenticacao.autenticar(new SolicitacaoLoginDTO(login, senhaIncorreta))
        );

        assertEquals("Senha incorreta.", excecao.getMessage());
        verify(passwordEncoder).matches(senhaIncorreta, hashNoBanco);
    }
}
