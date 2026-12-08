/*
 * SCRIPT DO PORTAL DA EMPRESA — Mandabaa B2B
 * Fluxo completo: Login/Cadastro de Empresa → Sessão → ESG por empresa → Cupons → PDV → Lotes
 */

const ENDERECO_API = window.location.protocol.startsWith('http')
    ? `${window.location.origin}/api`
    : 'http://localhost:8088/api';

const CHAVE_SESSAO_EMPRESA = 'mandabaa_empresa_sessao';

/* ================================================================
   GERENCIAMENTO DE SESSÃO DA EMPRESA
   ================================================================ */
function obterEmpresaLogada() {
    try {
        const dados = sessionStorage.getItem(CHAVE_SESSAO_EMPRESA);
        return dados ? JSON.parse(dados) : null;
    } catch (_) {
        return null;
    }
}

function salvarSessaoEmpresa(empresa) {
    sessionStorage.setItem(CHAVE_SESSAO_EMPRESA, JSON.stringify(empresa));
}

function limparSessaoEmpresa() {
    sessionStorage.removeItem(CHAVE_SESSAO_EMPRESA);
}

function obterEmpresaId() {
    const empresa = obterEmpresaLogada();
    return empresa ? empresa.empresaId : null;
}

function obterTokenJwtEmpresa() {
    const empresa = obterEmpresaLogada();
    return empresa && empresa.token ? empresa.token : null;
}

function cabecalhosAutenticadosEmpresa(extras = {}) {
    const cabecalhos = { ...extras };
    const token = obterTokenJwtEmpresa();
    if (token) {
        cabecalhos['Authorization'] = `Bearer ${token}`;
    }
    return cabecalhos;
}

function tratarSessaoExpiradaSeNecessario(resposta) {
    if (resposta && (resposta.status === 401 || resposta.status === 403)) {
        limparSessaoEmpresa();
        aplicarEstadoSessaoEmpresa();
        exibirAviso('Sessão expirada ou sem permissão. Faça login novamente.', 'erro');
        return true;
    }
    return false;
}

/* ================================================================
   CONTROLE DE TELAS (VISITANTE vs. LOGADA)
   ================================================================ */
function aplicarEstadoSessaoEmpresa() {
    const empresa = obterEmpresaLogada();

    const secaoVisitante = document.getElementById('secao-empresa-visitante');
    const secaoLogado    = document.getElementById('secao-empresa-logado');
    const navLogado      = document.getElementById('nav-empresa-logado');
    const navVisitante   = document.getElementById('nav-empresa-visitante');
    const acoesDeslogado = document.getElementById('acoes-empresa-deslogado');
    const acoesLogado    = document.getElementById('acoes-empresa-logado');

    if (empresa) {
        // Empresa ESTÁ autenticada
        secaoVisitante.classList.add('oculto');
        secaoLogado.classList.add('visivel');
        navLogado.classList.add('visivel');
        if (navVisitante) navVisitante.classList.add('oculto');
        acoesDeslogado.classList.add('oculto');
        acoesLogado.classList.remove('oculto');

        document.getElementById('header-nome-empresa').textContent = empresa.nomeFantasia || 'Empresa';

        // Mostra a aba ESG por padrão ao entrar
        mostrarAbaEmpresa('esg');
    } else {
        // Empresa NÃO está autenticada
        secaoVisitante.classList.remove('oculto');
        secaoLogado.classList.remove('visivel');
        navLogado.classList.remove('visivel');
        if (navVisitante) navVisitante.classList.remove('oculto');
        acoesDeslogado.classList.remove('oculto');
        acoesLogado.classList.add('oculto');

        mostrarVisaoEmpresa('inicio');
    }
}

function mostrarVisaoEmpresa(visao) {
    document.querySelectorAll('.visao-empresa-visitante').forEach(v => v.classList.add('oculto'));
    const alvo = document.getElementById(`visao-empresa-${visao}`);
    if (alvo) alvo.classList.remove('oculto');
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function irParaSecaoEmpresa(idSecao) {
    mostrarVisaoEmpresa('inicio');
    setTimeout(() => {
        const destino = document.getElementById(idSecao);
        if (destino) destino.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 50);
}

function irParaInicioEmpresa() {
    const empresa = obterEmpresaLogada();
    if (empresa) {
        mostrarAbaEmpresa('esg');
    } else {
        mostrarVisaoEmpresa('inicio');
    }
}

function fazerLogoutEmpresa() {
    limparSessaoEmpresa();
    aplicarEstadoSessaoEmpresa();
    exibirAviso('Você saiu do portal da empresa.', 'sucesso');
}

/* ================================================================
   AUTENTICAÇÃO DE EMPRESA — LOGIN
   ================================================================ */
async function executarLoginEmpresa(evento) {
    if (evento) evento.preventDefault();

    const login = document.getElementById('empresa-login-id').value.trim();
    const senha = document.getElementById('empresa-login-senha').value.trim();

    if (!login || !senha) {
        exibirAviso('Informe e-mail/CNPJ e senha.', 'erro');
        return;
    }

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json; charset=utf-8' },
            body: JSON.stringify({ login, senha })
        });

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados && dados.empresaId) {
            salvarSessaoEmpresa(dados);
            aplicarEstadoSessaoEmpresa();
            exibirAviso(`Bem-vinda, ${dados.nomeFantasia}.`, 'sucesso');
        } else {
            const msg = (dados && dados.mensagem) || 'E-mail, CNPJ ou senha inválidos.';
            exibirAviso(msg, 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

/* ================================================================
   AUTENTICAÇÃO DE EMPRESA — CADASTRO
   ================================================================ */
async function executarCadastroEmpresa(evento) {
    if (evento) evento.preventDefault();

    const nomeFantasia = document.getElementById('cad-emp-nome').value.trim();
    const razaoSocial  = document.getElementById('cad-emp-razao').value.trim();
    const cnpj         = document.getElementById('cad-emp-cnpj').value.trim();
    const email        = document.getElementById('cad-emp-email').value.trim();
    const ramoAtuacao  = document.getElementById('cad-emp-ramo').value;
    const descricao    = document.getElementById('cad-emp-desc').value.trim();
    const senha        = document.getElementById('cad-emp-senha').value.trim();

    if (!nomeFantasia || !email || !senha) {
        exibirAviso('Preencha todos os campos obrigatórios.', 'erro');
        return;
    }

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/auth/cadastro`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json; charset=utf-8' },
            body: JSON.stringify({ nomeFantasia, razaoSocial, cnpj, email, ramoAtuacao, descricao, senha })
        });

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados && dados.empresaId) {
            salvarSessaoEmpresa(dados);
            aplicarEstadoSessaoEmpresa();
            exibirAviso(`Empresa cadastrada. Bem-vinda, ${dados.nomeFantasia}.`, 'sucesso');
        } else {
            const msg = (dados && dados.mensagem) || 'Erro ao realizar cadastro da empresa.';
            exibirAviso(msg, 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

/* ================================================================
   NAVEGAÇÃO ENTRE ABAS DO PORTAL EMPRESA
   ================================================================ */
function mostrarAbaEmpresa(nomeAba) {
    document.querySelectorAll('#secao-empresa-logado .aba-conteudo').forEach(a => a.classList.remove('ativa'));
    document.querySelectorAll('#nav-empresa-logado .botao-aba').forEach(b => b.classList.remove('ativa'));

    const alvo = document.getElementById(`aba-${nomeAba}`);
    if (alvo) alvo.classList.add('ativa');

    const botao = document.querySelector(`#nav-empresa-logado .botao-aba[data-aba="${nomeAba}"]`);
    if (botao) botao.classList.add('ativa');

    if (nomeAba === 'esg')      carregarRelatorioEsg();
    if (nomeAba === 'ofertas')  carregarOfertasEmpresa();
    if (nomeAba === 'validador') carregarCashbacksPendentes();
    if (nomeAba === 'lotes')    carregarLotes();
}

/* ================================================================
   1. RELATÓRIO DE IMPACTO AMBIENTAL (ESG) — por empresa logada
   ================================================================ */
async function carregarRelatorioEsg() {
    const empresaId = obterEmpresaId();
    if (!empresaId) return;

    // Preenche dados da empresa no certificado
    const empresa = obterEmpresaLogada();
    if (empresa) {
        document.getElementById('cert-nome-empresa').textContent = empresa.nomeFantasia || '—';
        document.getElementById('cert-cnpj').textContent = empresa.cnpj || '—';
        document.getElementById('cert-ramo').textContent = empresa.ramoAtuacao || '—';
        document.getElementById('cert-data').textContent = new Date().toLocaleDateString('pt-BR');
    }

    let dados = {
        totalPetRecolhidoKg: 0,
        co2EvitadoKg: 0,
        energiaPoupadaKwh: 0,
        aguaEconomizadaLitros: 0,
        equivalenteArvoresSalvas: 0,
        totalCuponsValidados: 0,
        codigoAutenticidadeCertificado: 'MDB-ESG-...'
    };

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/relatorio-esg?empresaId=${empresaId}`, {
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) dados = JSON.parse(texto);
        }
    } catch (_) { /* fallback com zeros */ }

    document.getElementById('esg-pet-total').textContent         = `${Number(dados.totalPetRecolhidoKg).toFixed(1).replace('.', ',')} kg`;
    document.getElementById('esg-co2').textContent               = `${Number(dados.co2EvitadoKg).toFixed(1).replace('.', ',')} kg`;
    document.getElementById('esg-energia').textContent           = `${Number(dados.energiaPoupadaKwh).toFixed(1).replace('.', ',')} kWh`;
    document.getElementById('esg-agua').textContent              = `${Number(dados.aguaEconomizadaLitros).toFixed(0)} L`;
    document.getElementById('esg-arvores').textContent           = `${Number(dados.equivalenteArvoresSalvas).toFixed(1).replace('.', ',')} árvores`;
    document.getElementById('esg-cupons-validados').textContent  = dados.totalCuponsValidados || 0;

    if (dados.codigoAutenticidadeCertificado) {
        document.getElementById('cert-codigo').textContent = dados.codigoAutenticidadeCertificado;
    }
}

/* ================================================================
   2. GESTÃO DE CUPONS E OFERTAS — apenas da empresa logada
   ================================================================ */
async function carregarOfertasEmpresa() {
    const empresaId = obterEmpresaId();
    const corpo = document.getElementById('tabela-ofertas-corpo');
    corpo.innerHTML = '<tr><td colspan="8" style="text-align:center;">Carregando...</td></tr>';

    let ofertas = [];
    try {
        const url = empresaId
            ? `${ENDERECO_API}/empresa/ofertas?empresaId=${empresaId}`
            : `${ENDERECO_API}/ofertas`;
        const resposta = await fetch(url, {
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) ofertas = JSON.parse(texto);
        }
    } catch (_) { /* fallback */ }

    if (!ofertas.length) {
        corpo.innerHTML = '<tr><td colspan="8" style="text-align:center; color:var(--texto-suave);">Nenhum cupom cadastrado para esta empresa ainda.</td></tr>';
        return;
    }

    ofertas.sort((a, b) => (a.id ?? 0) - (b.id ?? 0));
    corpo.innerHTML = '';
    ofertas.forEach(o => {
        const tr = document.createElement('tr');
        const badgeTipo = o.tipo === 'CASHBACK'
            ? '<span class="selo selo-cashback">Cashback</span>'
            : '<span class="selo selo-cupom">Cupom</span>';

        const statusBadge = !o.ativa
            ? '<span class="selo selo-expirado">Inativa</span>'
            : (o.estoque > 0
                ? '<span class="selo selo-disponivel">Ativo</span>'
                : '<span class="selo selo-esgotada">Esgotado</span>');

        const validade = o.validade
            ? ` · até ${new Date(o.validade + 'T00:00:00').toLocaleDateString('pt-BR')}`
            : '';
        const promocao = o.promocional ? ' · promoção' : '';

        tr.innerHTML = `
            <td><strong>${escaparHtml(o.titulo)}</strong><div style="font-size:0.76rem;color:var(--texto-suave);">${escaparHtml(o.descricao)}${validade}${promocao}</div></td>
            <td>${badgeTipo}</td>
            <td style="white-space:nowrap;"><strong>${o.custoPontos}</strong> pts</td>
            <td style="white-space:nowrap;">${o.estoque} un.</td>
            <td>${o.quantidadeResgatada ?? 0}</td>
            <td>${o.quantidadeUtilizada ?? 0}</td>
            <td>${statusBadge}</td>
            <td><button type="button" class="botao-secundario botao-acao-tabela">${o.ativa ? 'Desativar' : 'Ativar'}</button></td>
        `;
        tr.querySelector('button').onclick = () => alterarAtivacaoOferta(o.id, !o.ativa);
        corpo.appendChild(tr);
    });
}

/* Textos digitados por empresas nunca são interpretados como HTML. */
function escaparHtml(texto) {
    return String(texto ?? '').replace(/[&<>"']/g,
        c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

async function alterarAtivacaoOferta(ofertaId, ativa) {
    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/ofertas/${ofertaId}/ativacao?ativa=${ativa}`, {
            method: 'PATCH',
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;
        exibirAviso(
            resposta.ok ? (ativa ? 'Oferta ativada.' : 'Oferta desativada.') : 'Não foi possível alterar a oferta.',
            resposta.ok ? 'sucesso' : 'erro'
        );
        carregarOfertasEmpresa();
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

function alternarCampoPromocao() {
    const marcada = document.getElementById('oferta-promocional').checked;
    document.getElementById('box-inicio-promocao').classList.toggle('oculto', !marcada);
}

function abrirModalNovaOferta() {
    document.getElementById('form-nova-oferta').reset();
    document.getElementById('box-campo-cashback').classList.add('oculto');
    document.getElementById('box-inicio-promocao').classList.add('oculto');
    document.getElementById('modal-nova-oferta').classList.remove('oculto');
}

function fecharModalNovaOferta() {
    document.getElementById('modal-nova-oferta').classList.add('oculto');
}

function alternarCampoCashback() {
    const tipo = document.getElementById('oferta-tipo').value;
    document.getElementById('box-campo-cashback').classList.toggle('oculto', tipo !== 'CASHBACK');
}

async function salvarNovaOferta(evento) {
    evento.preventDefault();
    const empresaId = obterEmpresaId();
    const empresa   = obterEmpresaLogada();

    const titulo        = document.getElementById('oferta-titulo').value.trim();
    const descricao     = document.getElementById('oferta-descricao').value.trim();
    const tipo          = document.getElementById('oferta-tipo').value;
    const custoPontos   = parseInt(document.getElementById('oferta-custo').value);
    const estoque       = parseInt(document.getElementById('oferta-estoque').value);
    const condicoes     = document.getElementById('oferta-condicoes').value.trim();
    const validade      = document.getElementById('oferta-validade').value || null;
    const valorCashback = tipo === 'CASHBACK'
        ? parseFloat(document.getElementById('oferta-valor-cashback').value) || null
        : null;
    const percentualCashback = tipo === 'CASHBACK'
        ? parseFloat(document.getElementById('oferta-percentual').value) || null
        : null;
    const promocional    = document.getElementById('oferta-promocional').checked;
    const inicioValidade = promocional ? (document.getElementById('oferta-inicio').value || null) : null;

    // Usa o nome fantasia da empresa logada como parceiro
    const parceiro = empresa ? (empresa.nomeFantasia || 'Empresa Parceira') : 'Empresa Parceira';

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/ofertas`, {
            method: 'POST',
            headers: cabecalhosAutenticadosEmpresa({ 'Content-Type': 'application/json; charset=utf-8' }),
            body: JSON.stringify({
                empresaId, titulo, descricao, parceiro, tipo, custoPontos, estoque, condicoes,
                valorCashback, percentualCashback, validade, promocional, inicioValidade
            })
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;

        if (resposta.ok) {
            fecharModalNovaOferta();
            exibirAviso('Oferta cadastrada com sucesso.', 'sucesso');
            carregarOfertasEmpresa();
        } else {
            // O formulário continua aberto para a empresa corrigir o que o servidor apontou.
            const erro = await resposta.json().catch(() => null);
            exibirAviso((erro && erro.mensagem) || 'Erro ao cadastrar oferta.', 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

/* ================================================================
   3. VALIDADOR NO CAIXA / PDV
   ================================================================ */
async function executarValidacaoCupom() {
    const input     = document.getElementById('codigo-validar-input');
    const codigo    = input.value.trim().toUpperCase();
    const boxRes    = document.getElementById('box-resultado-validacao');
    const resTitulo = document.getElementById('res-val-titulo');
    const resMsg    = document.getElementById('res-val-msg');
    const resDet    = document.getElementById('res-val-detalhes');

    if (!codigo) {
        exibirAviso('Digite o código do cupom.', 'erro');
        return;
    }

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/cupons/validar`, {
            method: 'POST',
            headers: cabecalhosAutenticadosEmpresa({ 'Content-Type': 'application/json' }),
            body: JSON.stringify({ codigoComprovante: codigo })
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;

        const dados = await resposta.json();
        boxRes.classList.remove('oculto');

        if (dados.valido) {
            boxRes.className = 'resultado-validacao';
            resTitulo.replaceChildren(
                criarIconeSvg('check-circle', 'icone-verde icone-inline'),
                document.createTextNode(' Cupom válido — desconto aplicado')
            );
            resTitulo.style.color = 'var(--verde-primario)';
            resMsg.textContent = `${dados.tituloOferta} (${dados.parceiro || 'Parceiro'})`;
            resDet.textContent = `Código: ${dados.codigoComprovante} · ${dados.pontosDescontados} pontos · Status: UTILIZADO.`;
            input.value = '';
            exibirAviso('Cupom validado e baixado no caixa.', 'sucesso');
            carregarRelatorioEsg(); // Atualiza métricas
        } else {
            boxRes.className = 'resultado-validacao invalido';
            resTitulo.replaceChildren(
                criarIconeSvg('x-circle', 'icone-erro icone-inline'),
                document.createTextNode(' Cupom inválido ou já utilizado')
            );
            resTitulo.style.color = 'var(--vermelho)';
            resMsg.textContent = dados.mensagem;
            resDet.textContent = dados.tituloOferta ? `Oferta vinculada: ${dados.tituloOferta}` : '';
            exibirAviso(dados.mensagem, 'erro');
        }
    } catch (_) {
        exibirAviso('Erro ao conectar ao validador.', 'erro');
    }
}

async function carregarCashbacksPendentes() {
    const corpo = document.getElementById('tabela-cashbacks-corpo');
    if (!corpo) return;
    corpo.innerHTML = '<tr><td colspan="6" style="text-align:center;">Carregando solicitações...</td></tr>';

    let pendentes = [];
    try {
        const resposta = await fetch(`${ENDERECO_API}/resgates/cashback/pendentes`, {
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) pendentes = JSON.parse(texto);
        }
    } catch (_) { /* fallback */ }

    if (!pendentes.length) {
        corpo.innerHTML = '<tr><td colspan="6" style="text-align:center; color:var(--texto-suave);">Nenhuma solicitação de cashback pendente no momento.</td></tr>';
        return;
    }

    corpo.innerHTML = '';
    pendentes.forEach(item => {
        const valorFormatado = item.percentualCashback != null
            ? `${item.percentualCashback}%`
            : (item.valorCashback != null
                ? `R$ ${Number(item.valorCashback).toFixed(2).replace('.', ',')}`
                : `R$ ${(Number(item.pontosDescontados || 0) * 0.02).toFixed(2).replace('.', ',')}`);

        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>#${item.resgateId}</td>
            <td><strong>${escaparHtml(item.tituloOferta || 'Cashback')}</strong><div style="font-size:0.75rem; color:var(--texto-suave);">Cód: ${escaparHtml(item.codigoComprovante || '—')}</div></td>
            <td><code>${escaparHtml(item.formaRecebimento || '—')}</code></td>
            <td><strong>${valorFormatado}</strong></td>
            <td>${item.pontosDescontados} pts</td>
            <td>
                <button class="botao-primario botao-compacto" onclick="confirmarPagamentoCashbackEmpresa(${item.resgateId})">
                    ${iconeSvg('check2-circle', 'icone-inline')} Confirmar PIX
                </button>
            </td>
        `;
        corpo.appendChild(tr);
    });
}

async function confirmarPagamentoCashbackEmpresa(resgateId) {
    try {
        const resposta = await fetch(`${ENDERECO_API}/resgates/${resgateId}/confirmar-pagamento`, {
            method: 'PATCH',
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados) {
            exibirAviso(`Pagamento de cashback #${resgateId} confirmado.`, 'sucesso');
            carregarCashbacksPendentes();
        } else {
            exibirAviso((dados && dados.mensagem) || 'Erro ao confirmar pagamento.', 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

/* ================================================================
   4. LOTES DE MATÉRIA-PRIMA (PET)
   ================================================================ */
async function carregarLotes() {
    const empresaId = obterEmpresaId();
    const corpo = document.getElementById('tabela-lotes-corpo');
    let lotes = [];

    try {
        const url = empresaId
            ? `${ENDERECO_API}/empresa/lotes?empresaId=${empresaId}`
            : `${ENDERECO_API}/empresa/lotes`;
        const resposta = await fetch(url, {
            headers: cabecalhosAutenticadosEmpresa()
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) lotes = JSON.parse(texto);
        }
    } catch (_) { /* fallback */ }

    if (!lotes.length) {
        corpo.innerHTML = '<tr><td colspan="6" style="text-align:center; color:var(--texto-suave);">Nenhuma ordem de lote solicitada ainda.</td></tr>';
        return;
    }

    corpo.innerHTML = '';
    lotes.forEach(l => {
        const tr = document.createElement('tr');
        tr.innerHTML = `
            <td>#${l.id}</td>
            <td><span class="celula-icone">${iconeSvg('geo-alt', 'icone-verde icone-inline')} ${escaparHtml(l.pontoColeta)}</span></td>
            <td><strong>${l.pesoKg} kg</strong></td>
            <td>${escaparHtml(l.dataPrevista || 'A definir')}</td>
            <td><span class="celula-icone">${iconeSvg('truck', 'icone-verde icone-inline')} ${escaparHtml(l.transportadora)}</span></td>
            <td><span class="selo selo-pendente">${escaparHtml(l.status)}</span></td>
        `;
        corpo.appendChild(tr);
    });
}

function abrirModalSolicitarLote() {
    document.getElementById('modal-solicitar-lote').classList.remove('oculto');
}

function fecharModalSolicitarLote() {
    document.getElementById('modal-solicitar-lote').classList.add('oculto');
}

async function salvarSolicitacaoLote(evento) {
    evento.preventDefault();
    const empresaId   = obterEmpresaId();
    const empresa     = obterEmpresaLogada();
    const empresaNome = empresa ? (empresa.nomeFantasia || 'Empresa') : 'Empresa';
    const pontoColeta = document.getElementById('lote-ponto').value;
    const pesoKg      = parseFloat(document.getElementById('lote-peso').value);
    const transportadora = document.getElementById('lote-transportadora').value.trim();

    fecharModalSolicitarLote();

    try {
        const resposta = await fetch(`${ENDERECO_API}/empresa/lotes`, {
            method: 'POST',
            headers: cabecalhosAutenticadosEmpresa({ 'Content-Type': 'application/json; charset=utf-8' }),
            body: JSON.stringify({ empresaNome, empresaId, pontoColeta, pesoKg, transportadora })
        });
        if (tratarSessaoExpiradaSeNecessario(resposta)) return;

        if (resposta.ok) {
            exibirAviso('Ordem de coleta de lote criada com sucesso.', 'sucesso');
            carregarLotes();
        } else {
            exibirAviso('Erro ao criar ordem de lote.', 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor.', 'erro');
    }
}

/* ================================================================
   AVISO FLUTUANTE
   ================================================================ */
let timerAviso = null;
function exibirAviso(mensagem, tipo) {
    const aviso = document.getElementById('aviso-flutuante');
    aviso.textContent = mensagem;
    aviso.className = `aviso-flutuante ${tipo}`;
    if (timerAviso) clearTimeout(timerAviso);
    timerAviso = setTimeout(() => {
        aviso.className = 'aviso-flutuante oculto';
    }, 4000);
}

/* ================================================================
   INICIALIZAÇÃO
   ================================================================ */
document.addEventListener('DOMContentLoaded', () => {
    aplicarEstadoSessaoEmpresa();
});
