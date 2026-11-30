package com.mandabaa.seguranca;

import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes unitários para o ProvedorTokenJwt (Sprint 6 - TDD).
 */
class ProvedorTokenJwtTest {

    private ProvedorTokenJwt provedor;

    @BeforeEach
    void setup() {
        provedor = new ProvedorTokenJwt("ChaveSegredoDeTesteParaValidacaoDoTokenJwtComMaisDe256Bits123456!", 2);
    }

    @Test
    @DisplayName("Deve gerar token JWT válido com claims de usuário e perfil")
    void deveGerarEValidarTokenComSucesso() {
        Usuario usuario = Usuario.builder()
                .id(1L)
                .nome("Alex Silva")
                .email("alex@mandabaa.com")
                .cpf("12345678900")
                .perfil(Perfil.USUARIO)
                .build();

        String token = provedor.gerarToken(usuario);

        assertNotNull(token);
        assertFalse(token.isBlank());
        assertTrue(provedor.validarToken(token));

        UsuarioAutenticado extraido = provedor.extrairUsuario(token);
        assertEquals(1L, extraido.getId());
        assertEquals("alex@mandabaa.com", extraido.getEmail());
        assertEquals("Alex Silva", extraido.getNome());
        assertEquals(Perfil.USUARIO, extraido.getPerfil());
    }

    @Test
    @DisplayName("Deve gerar token JWT para perfil EMPRESA")
    void deveGerarTokenParaPerfilEmpresa() {
        Usuario empresa = Usuario.builder()
                .id(2L)
                .nome("Cooperativa Verde")
                .email("cooperativa@verde.com")
                .perfil(Perfil.EMPRESA)
                .build();

        String token = provedor.gerarToken(empresa);

        assertTrue(provedor.validarToken(token));
        UsuarioAutenticado extraido = provedor.extrairUsuario(token);
        assertEquals(Perfil.EMPRESA, extraido.getPerfil());
    }

    @Test
    @DisplayName("Deve invalidar token malformado ou adulterado")
    void deveRecusarTokenAdulterado() {
        assertFalse(provedor.validarToken("token.invalido.adulterado"));
        assertFalse(provedor.validarToken(null));
        assertFalse(provedor.validarToken(""));
    }
}
