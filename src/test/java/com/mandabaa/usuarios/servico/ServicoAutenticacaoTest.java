package com.mandabaa.usuarios.servico;

import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.dto.RespostaAuthDTO;
import com.mandabaa.usuarios.dto.SolicitacaoCadastroDTO;
import com.mandabaa.usuarios.dto.SolicitacaoLoginDTO;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ServicoAutenticacaoTest {

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ProvedorTokenJwt provedorTokenJwt;

    @InjectMocks
    private ServicoAutenticacao servicoAutenticacao;

    @Test
    @DisplayName("Deve autenticar usuário com sucesso quando credenciais estiverem corretas e gerar JWT")
    void deveAutenticarComSucesso() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .senha("$2a$10$hashBCryptExemplo")
                .saldoPontos(1250)
                .perfil(Perfil.USUARIO)
                .build();

        when(repositorioUsuario.findByEmail("alex@mandabaa.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("123456", "$2a$10$hashBCryptExemplo")).thenReturn(true);
        when(provedorTokenJwt.gerarToken(usuario)).thenReturn("mocked.jwt.token");

        RespostaAuthDTO resposta = servicoAutenticacao.autenticar(new SolicitacaoLoginDTO("alex@mandabaa.com", "123456"));

        assertNotNull(resposta);
        assertEquals(1L, resposta.getUsuarioId());
        assertEquals("Alex Silva", resposta.getNome());
        assertEquals(1250, resposta.getSaldoPontos());
        assertEquals("mocked.jwt.token", resposta.getToken());
        assertEquals("Bearer", resposta.getTipo());
        assertEquals(Perfil.USUARIO, resposta.getPerfil());
        verify(passwordEncoder).matches("123456", "$2a$10$hashBCryptExemplo");
    }

    @Test
    @DisplayName("Deve falhar autenticação quando senha BCrypt for incorreta")
    void deveFalharQuandoSenhaIncorreta() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .senha("$2a$10$hashBCryptExemplo")
                .saldoPontos(1250)
                .build();

        when(repositorioUsuario.findByEmail("alex@mandabaa.com")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("errada", "$2a$10$hashBCryptExemplo")).thenReturn(false);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                servicoAutenticacao.autenticar(new SolicitacaoLoginDTO("alex@mandabaa.com", "errada")));

        assertEquals("Senha incorreta.", ex.getMessage());
        verify(provedorTokenJwt, never()).gerarToken(any());
    }

    @Test
    @DisplayName("Deve falhar autenticação quando usuário não existir")
    void deveFalharQuandoUsuarioNaoExiste() {
        when(repositorioUsuario.findByEmail("naoexiste@mandabaa.com")).thenReturn(Optional.empty());
        when(repositorioUsuario.findByEmailOrCpf("naoexiste@mandabaa.com", "naoexiste@mandabaa.com")).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoExcecao.class, () ->
                servicoAutenticacao.autenticar(new SolicitacaoLoginDTO("naoexiste@mandabaa.com", "123456")));
    }

    @Test
    @DisplayName("Deve cadastrar novo usuário criptografando senha com BCrypt e gerando JWT")
    void deveCadastrarNovoUsuarioComSaldoZero() {
        when(repositorioUsuario.existsByEmail("novo@mandabaa.com")).thenReturn(false);
        when(passwordEncoder.encode("senha123")).thenReturn("$2a$10$hashCodificado");
        when(repositorioUsuario.save(any(Usuario.class))).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            u.setId(99L);
            return u;
        });
        when(provedorTokenJwt.gerarToken(any(Usuario.class))).thenReturn("jwt.novo.usuario");

        SolicitacaoCadastroDTO solicitacao = new SolicitacaoCadastroDTO("Novo Usuario", "novo@mandabaa.com", "11122233344", "senha123");
        RespostaAuthDTO resposta = servicoAutenticacao.cadastrar(solicitacao);

        assertNotNull(resposta);
        assertEquals(99L, resposta.getUsuarioId());
        assertEquals("Novo Usuario", resposta.getNome());
        assertEquals(0, resposta.getSaldoPontos());
        assertEquals("jwt.novo.usuario", resposta.getToken());
        assertEquals(Perfil.USUARIO, resposta.getPerfil());
        verify(passwordEncoder).encode("senha123");
        verify(repositorioUsuario).save(any(Usuario.class));
    }
}
