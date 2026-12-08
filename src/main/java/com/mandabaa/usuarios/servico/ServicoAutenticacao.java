package com.mandabaa.usuarios.servico;

import com.mandabaa.comum.excecao.RecursoNaoEncontradoExcecao;
import com.mandabaa.seguranca.ProvedorTokenJwt;
import com.mandabaa.usuarios.dto.RespostaAuthDTO;
import com.mandabaa.usuarios.dto.SolicitacaoCadastroDTO;
import com.mandabaa.usuarios.dto.SolicitacaoLoginDTO;
import com.mandabaa.usuarios.entidade.Perfil;
import com.mandabaa.usuarios.entidade.Usuario;
import com.mandabaa.usuarios.repositorio.RepositorioUsuario;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Serviço responsável pelos fluxos de autenticação, registro e gestão de credenciais seguras.
 */
@Service
@RequiredArgsConstructor
public class ServicoAutenticacao {

    private static final String TIPO_TOKEN_PADRAO = "Bearer";
    private static final String MENSAGEM_LOGIN_SUCESSO = "Autenticação realizada com sucesso!";
    private static final String MENSAGEM_CADASTRO_SUCESSO = "Cadastro realizado com sucesso! Bem-vindo(a) ao Mandabaa.";

    private final RepositorioUsuario repositorioUsuario;
    private final PasswordEncoder passwordEncoder;
    private final ProvedorTokenJwt provedorTokenJwt;

    @Transactional
    public RespostaAuthDTO autenticar(SolicitacaoLoginDTO solicitacao) {
        validarDadosLogin(solicitacao);

        Usuario usuario = buscarUsuarioPorIdentificador(solicitacao.getLogin().trim());
        validarESincronizarSenha(usuario, solicitacao.getSenha().trim());

        return montarRespostaAutenticada(usuario, MENSAGEM_LOGIN_SUCESSO);
    }

    @Transactional
    public RespostaAuthDTO cadastrar(SolicitacaoCadastroDTO solicitacao) {
        validarDadosCadastro(solicitacao);

        String emailLimpo = solicitacao.getEmail().trim().toLowerCase();
        String cpfLimpo = formatarCpf(solicitacao.getCpf());

        Usuario novoUsuario = Usuario.builder()
                .nome(solicitacao.getNome().trim())
                .email(emailLimpo)
                .cpf(cpfLimpo)
                .senha(passwordEncoder.encode(solicitacao.getSenha().trim()))
                .saldoPontos(0)
                .perfil(Perfil.USUARIO)
                .build();

        novoUsuario = repositorioUsuario.save(novoUsuario);

        return montarRespostaAutenticada(novoUsuario, MENSAGEM_CADASTRO_SUCESSO);
    }

    private void validarDadosLogin(SolicitacaoLoginDTO solicitacao) {
        if (solicitacao == null || solicitacao.getLogin() == null || solicitacao.getLogin().isBlank()) {
            throw new IllegalArgumentException("E-mail ou CPF é obrigatório para login.");
        }
        if (solicitacao.getSenha() == null || solicitacao.getSenha().isBlank()) {
            throw new IllegalArgumentException("Senha é obrigatória.");
        }
    }

    private Usuario buscarUsuarioPorIdentificador(String login) {
        String loginLimpo = login.toLowerCase();
        return repositorioUsuario.findByEmail(loginLimpo)
                .or(() -> repositorioUsuario.findByEmailOrCpf(loginLimpo, login))
                .orElseThrow(() -> new RecursoNaoEncontradoExcecao("Usuário não encontrado com as credenciais fornecidas."));
    }

    private void validarESincronizarSenha(Usuario usuario, String senhaInformada) {
        if (usuario.getSenha() == null) {
            throw new IllegalArgumentException("Senha incorreta.");
        }

        boolean senhaValida;
        if (isHashBcrypt(usuario.getSenha())) {
            senhaValida = passwordEncoder.matches(senhaInformada, usuario.getSenha());
        } else {
            // Migração de senhas legadas em texto plano para BCrypt
            senhaValida = usuario.getSenha().equals(senhaInformada);
            if (senhaValida) {
                usuario.setSenha(passwordEncoder.encode(senhaInformada));
                repositorioUsuario.save(usuario);
            }
        }

        if (!senhaValida) {
            throw new IllegalArgumentException("Senha incorreta.");
        }
    }

    private void validarDadosCadastro(SolicitacaoCadastroDTO solicitacao) {
        if (solicitacao == null) {
            throw new IllegalArgumentException("Dados de cadastro não informados.");
        }
        if (solicitacao.getNome() == null || solicitacao.getNome().trim().length() < 3) {
            throw new IllegalArgumentException("Nome completo deve ter pelo menos 3 caracteres.");
        }
        com.mandabaa.comum.Validacoes.exigirTamanho(solicitacao.getNome(), "O nome");
        if (!com.mandabaa.comum.Validacoes.emailValido(solicitacao.getEmail())) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
        if (solicitacao.getSenha() == null || solicitacao.getSenha().trim().length() < 6) {
            throw new IllegalArgumentException("Senha deve ter pelo menos 6 caracteres.");
        }

        String emailLimpo = solicitacao.getEmail().trim().toLowerCase();
        if (repositorioUsuario.existsByEmail(emailLimpo)) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este e-mail.");
        }

        String cpfBruto = solicitacao.getCpf();
        String cpfLimpo = formatarCpf(cpfBruto);
        if (cpfBruto != null && !cpfBruto.isBlank() && (cpfLimpo == null || cpfLimpo.length() != 11)) {
            throw new IllegalArgumentException("CPF inválido. Informe 11 dígitos numéricos ou deixe o campo em branco.");
        }
        if (cpfLimpo != null && repositorioUsuario.existsByCpf(cpfLimpo)) {
            throw new IllegalArgumentException("Já existe um usuário cadastrado com este CPF.");
        }
    }

    private RespostaAuthDTO montarRespostaAutenticada(Usuario usuario, String mensagem) {
        String token = provedorTokenJwt.gerarToken(usuario);

        return RespostaAuthDTO.builder()
                .usuarioId(usuario.getId())
                .nome(usuario.getNome())
                .email(usuario.getEmail())
                .cpf(usuario.getCpf())
                .saldoPontos(usuario.getSaldoPontos())
                .perfil(usuario.getPerfil() != null ? usuario.getPerfil() : Perfil.USUARIO)
                .token(token)
                .tipo(TIPO_TOKEN_PADRAO)
                .mensagem(mensagem)
                .build();
    }

    private String formatarCpf(String cpf) {
        if (cpf == null || cpf.isBlank()) {
            return null;
        }
        String digitos = cpf.replaceAll("[^0-9]", "");
        return digitos.isBlank() ? null : digitos;
    }

    private boolean isHashBcrypt(String senha) {
        return senha.startsWith("$2a$") || senha.startsWith("$2b$") || senha.startsWith("$2y$");
    }
}
