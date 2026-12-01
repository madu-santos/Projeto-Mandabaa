package com.mandabaa.usuarios.servico;

import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.dto.RespostaAuthDTO;
import com.mandabaa.usuarios.dto.SolicitacaoCadastroDTO;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Testes da Pessoa 4 (Sprint 6) — Cadastro quando CPF não for informado ou for inválido.
 */
@ExtendWith(MockitoExtension.class)
class ServicoAutenticacaoCpfTest {

    @Mock
    private RepositorioUsuario repositorioUsuario;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private ProvedorTokenJwt provedorTokenJwt;

    @InjectMocks
    private ServicoAutenticacao servicoAutenticacao;

    @ParameterizedTest(name = "CPF = [{0}]")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Pessoa 4: Quando CPF não for informado ou estiver em branco, deve gravar null (evitando colisão de unique '')")
    void deveGravarCpfNuloQuandoNaoInformado(String cpfInformado) {
        // GIVEN
        when(repositorioUsuario.existsByEmail("novo@mandabaa.com")).thenReturn(false);
        when(passwordEncoder.encode("123456")).thenReturn("$2a$10$hash");
        when(provedorTokenJwt.gerarToken(any(Usuario.class))).thenReturn("jwt.token");
        when(repositorioUsuario.save(any(Usuario.class))).thenAnswer(i -> {
            Usuario u = i.getArgument(0);
            u.setId(50L);
            return u;
        });

        SolicitacaoCadastroDTO dto = new SolicitacaoCadastroDTO("Maria Teste", "novo@mandabaa.com", cpfInformado, "123456");

        // WHEN
        RespostaAuthDTO resposta = servicoAutenticacao.cadastrar(dto);

        // THEN
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(repositorioUsuario).save(captor.capture());
        assertNull(captor.getValue().getCpf(), "CPF em branco deve ser salvo como null para não violar constraint UNIQUE");
        assertNull(resposta.getCpf());
        assertEquals(Perfil.USUARIO, captor.getValue().getPerfil());
    }

    @Test
    @DisplayName("Pessoa 4: Quando CPF for informado com quantidade inválida de dígitos, deve lançar IllegalArgumentException")
    void deveRecusarCpfComQuantidadeInvalidaDeDigitos() {
        // GIVEN
        when(repositorioUsuario.existsByEmail("invalido@mandabaa.com")).thenReturn(false);
        SolicitacaoCadastroDTO dto = new SolicitacaoCadastroDTO("Carlos Teste", "invalido@mandabaa.com", "12345", "123456");

        // WHEN / THEN
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> servicoAutenticacao.cadastrar(dto));

        assertTrue(ex.getMessage().contains("11 dígitos"));
        verify(repositorioUsuario, never()).save(any());
    }
}
