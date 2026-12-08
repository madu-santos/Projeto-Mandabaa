/*
 * SCRIPT FRONTEND — Mandabaa (Sprint 5 & 5.1)
 * Inclui:
 *   - Módulo de Autenticação (Entrada, Login, Cadastro e Logout)
 *   - US05: Consulta de Saldo e Carteira
 *   - US01: Histórico e Registro de Coletas de PET
 *   - US03: Benefícios, Resgates e Cashback
 */

const ENDERECO_API = window.location.protocol.startsWith('http')
    ? `${window.location.origin}/api`
    : 'http://localhost:8088/api';

const CHAVE_SESSAO = 'mandabaa_usuario_sessao';
let ofertaSelecionada = null;
let parceiroFiltrado = null;

/* ================================================================
   GERENCIAMENTO DE SESSÃO / USUÁRIO ATIVO
   ================================================================ */
function obterUsuarioLogado() {
    try {
        const dados = sessionStorage.getItem(CHAVE_SESSAO);
        return dados ? JSON.parse(dados) : null;
    } catch (_) {
        return null;
    }
}

function salvarSessao(usuario) {
    sessionStorage.setItem(CHAVE_SESSAO, JSON.stringify(usuario));
}

function limparSessao() {
    sessionStorage.removeItem(CHAVE_SESSAO);
}

function obterUsuarioId() {
    const usuario = obterUsuarioLogado();
    return usuario ? usuario.usuarioId : 1;
}

function obterTokenJwt() {
    const usuario = obterUsuarioLogado();
    return usuario && usuario.token ? usuario.token : null;
}

function cabecalhosAutenticados(extras = {}) {
    const cabecalhos = { ...extras };
    const token = obterTokenJwt();
    if (token) {
        cabecalhos['Authorization'] = `Bearer ${token}`;
    }
    return cabecalhos;
}

/* Token recusado (expirado ou servidor reiniciado): volta ao login em vez de mostrar saldo zerado. */
function tratarSessaoExpirada(resposta) {
    if (resposta.status !== 401) return false;
    if (obterUsuarioLogado()) {
        limparSessao();
        aplicarEstadoSessao();
        mostrarVisaoVisitante('login');
        exibirAviso('Sua sessão expirou. Entre novamente.', 'erro');
    }
    return true;
}

/* ================================================================
   CONTROLE DE TELAS (VISITANTE vs. LOGADO)
   ================================================================ */
function aplicarEstadoSessao() {
    const usuario = obterUsuarioLogado();

    const secaoVisitante = document.getElementById('secao-visitante');
    const secaoLogado = document.getElementById('secao-logado');
    const navLogado = document.getElementById('nav-logado');
    const navVisitante = document.getElementById('nav-visitante');
    const acoesDeslogado = document.getElementById('acoes-deslogado');
    const acoesLogado = document.getElementById('acoes-logado');

    if (usuario) {
        // Usuário ESTÁ autenticado
        secaoVisitante.classList.add('oculto');
        secaoLogado.classList.remove('oculto');
        navLogado.classList.remove('oculto');
        if (navVisitante) navVisitante.classList.add('oculto');
        acoesDeslogado.classList.add('oculto');
        acoesLogado.classList.remove('oculto');

        // Atualiza elementos visuais com dados do usuário
        const nomeIconePerfil = usuario.perfil === 'EMPRESA' ? 'building' : 'person';
        const rotuloPerfil = usuario.perfil === 'EMPRESA' ? ' (Empresa)' : '';
        document.getElementById('header-nome-usuario').textContent = `${usuario.nome || 'Reciclador'}${rotuloPerfil}`;

        const chipCarteira = document.getElementById('carteira-usuario-chip');
        if (chipCarteira) {
            chipCarteira.replaceChildren(
                criarIconeSvg(nomeIconePerfil, 'icone-inline'),
                document.createTextNode(` ${usuario.nome || 'Reciclador'}`)
            );
        }

        const avisoDemo = document.getElementById('aviso-conta-demo');
        if (avisoDemo) {
            const emailAtual = String(usuario.email || '').toLowerCase();
            const contaDemo = emailAtual === 'alex@mandabaa.com' || emailAtual === 'maria@mandabaa.com';
            avisoDemo.classList.toggle('oculto', !contaDemo);
        }

        // Carrega dados da conta
        mostrarAba('carteira');
    } else {
        // Usuário NÃO está autenticado (mostrar tela inicial pública)
        secaoVisitante.classList.remove('oculto');
        secaoLogado.classList.add('oculto');
        navLogado.classList.add('oculto');
        if (navVisitante) navVisitante.classList.remove('oculto');
        acoesDeslogado.classList.remove('oculto');
        acoesLogado.classList.add('oculto');

        mostrarVisaoVisitante('inicio');
    }
}

function mostrarVisaoVisitante(visao) {
    if (typeof fecharPontos === 'function') fecharPontos();
    document.querySelectorAll('.visao-visitante').forEach(v => v.classList.add('oculto'));
    const alvo = document.getElementById(`visao-${visao}`);
    if (alvo) alvo.classList.remove('oculto');
    window.scrollTo({ top: 0, behavior: 'smooth' });
}

function irParaSecaoVisitante(idSecao) {
    mostrarVisaoVisitante('inicio');
    setTimeout(() => {
        const destino = document.getElementById(idSecao);
        if (destino) destino.scrollIntoView({ behavior: 'smooth', block: 'start' });
    }, 50);
}

function irParaInicio() {
    const usuario = obterUsuarioLogado();
    if (usuario) {
        mostrarAba('carteira');
    } else {
        mostrarVisaoVisitante('inicio');
    }
}

/* ================================================================
   FLUXO DE AUTENTICAÇÃO (LOGIN, CADASTRO, LOGOUT)
   ================================================================ */
async function executarLogin(evento) {
    if (evento) evento.preventDefault();

    const login = document.getElementById('login-identificador').value.trim();
    const senha = document.getElementById('login-senha').value.trim();

    if (!login || !senha) {
        exibirAviso('Informe e-mail/CPF e senha.', 'erro');
        return;
    }

    try {
        const resposta = await fetch(`${ENDERECO_API}/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ login, senha })
        });

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados && dados.usuarioId) {
            salvarSessao(dados);
            aplicarEstadoSessao();
            exibirAviso(`Bem-vindo(a), ${dados.nome}.`, 'sucesso');
        } else {
            const msg = (dados && dados.mensagem) || 'E-mail, CPF ou senha inválidos.';
            exibirAviso(msg, 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor para efetuar login.', 'erro');
    }
}

async function executarCadastro(evento) {
    if (evento) evento.preventDefault();

    const nome = document.getElementById('cadastro-nome').value.trim();
    const email = document.getElementById('cadastro-email').value.trim();
    const cpfBruto = document.getElementById('cadastro-cpf').value.trim();
    const senha = document.getElementById('cadastro-senha').value.trim();

    if (!nome || !email || !senha) {
        exibirAviso('Preencha todos os campos obrigatórios.', 'erro');
        return;
    }

    const cpfDigitos = cpfBruto.replace(/[^0-9]/g, '');
    if (cpfBruto && cpfDigitos.length !== 11) {
        exibirAviso('CPF inválido. Informe 11 dígitos numéricos ou deixe o campo em branco.', 'erro');
        return;
    }
    const cpf = cpfDigitos || null;

    try {
        const resposta = await fetch(`${ENDERECO_API}/auth/cadastro`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ nome, email, cpf, senha })
        });

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados && dados.usuarioId) {
            salvarSessao(dados);
            aplicarEstadoSessao();
            exibirAviso(`Conta criada com sucesso. Olá, ${dados.nome}.`, 'sucesso');
        } else {
            const msg = (dados && dados.mensagem) || 'Erro ao realizar cadastro.';
            exibirAviso(msg, 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor para cadastrar.', 'erro');
    }
}

function fazerLogout() {
    limparSessao();
    aplicarEstadoSessao();
    exibirAviso('Você saiu da sua conta.', 'sucesso');
}

/* ================================================================
   NAVEGAÇÃO ENTRE ABAS DA ÁREA LOGADA
   ================================================================ */
function mostrarAba(nomeAba, parceiro = null) {
    parceiroFiltrado = parceiro;
    if (typeof fecharPontos === 'function') fecharPontos();
    document.querySelectorAll('.aba-conteudo').forEach(a => a.classList.remove('ativa'));
    document.querySelectorAll('.botao-aba').forEach(b => b.classList.remove('ativa'));

    const abaAlvo = document.getElementById(`aba-${nomeAba}`);
    if (abaAlvo) abaAlvo.classList.add('ativa');

    const botaoAlvo = document.querySelector(`#nav-logado .botao-aba[data-aba="${nomeAba}"]`);
    if (botaoAlvo) botaoAlvo.classList.add('ativa');

    if (nomeAba === 'carteira')   { carregarCarteira(); carregarHistoricoColetas(); }
    if (nomeAba === 'beneficios') { carregarOfertas(); }
    if (nomeAba === 'resgates')   { carregarMeusResgates(); }
    if (nomeAba === 'empresas')   { carregarEmpresasParceiras(); }
}

/* ================================================================
   US05 — CONSULTA DE SALDO E CARTEIRA
   ================================================================ */
async function carregarCarteira() {
    const usuarioId = obterUsuarioId();
    let dados = {
        saldoPontos:      0,
        equivalenteReais: 0.00,
        regraCalculo:     '1 kg de PET = 50 pontos • 100 pontos = R$ 2,00',
        semSaldo:         true
    };

    try {
        const resposta = await fetch(`${ENDERECO_API}/carteira/${usuarioId}`, {
            headers: cabecalhosAutenticados()
        });
        if (tratarSessaoExpirada(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) dados = JSON.parse(texto);
        }
    } catch (_) { /* fallback gracioso */ }

    document.getElementById('saldo-pontos').textContent =
        (dados.saldoPontos || 0).toLocaleString('pt-BR');
    document.getElementById('saldo-reais').textContent =
        `R$ ${Number(dados.equivalenteReais || 0).toFixed(2).replace('.', ',')}`;
    document.getElementById('saldo-area-beneficios').textContent =
        `${(dados.saldoPontos || 0).toLocaleString('pt-BR')} pontos`;
    if (dados.regraCalculo) {
        document.getElementById('regra-calculo').textContent = dados.regraCalculo;
    }

    const avisoSemSaldo = document.getElementById('aviso-sem-saldo');
    if (dados.semSaldo || dados.saldoPontos === 0) {
        avisoSemSaldo.classList.remove('oculto');
    } else {
        avisoSemSaldo.classList.add('oculto');
    }
    return dados.saldoPontos || 0;
}

function formatarReais(valor) {
    return `R$ ${Number(valor).toFixed(2).replace('.', ',')}`;
}

function formatarDataCurta(iso) {
    return new Date(iso + 'T00:00:00').toLocaleDateString('pt-BR');
}

function contar(quantidade, singular, plural) {
    return `${quantidade.toLocaleString('pt-BR')} ${quantidade === 1 ? singular : plural}`;
}

/* No percentual, o cashback é sobre a compra, até o valor equivalente aos pontos. */
function descreverCashback(valor, percentual, pontos) {
    if (percentual != null) {
        return `${Number(percentual).toLocaleString('pt-BR')}% da compra (até ${formatarReais(pontos * 0.02)})`;
    }
    return formatarReais(valor != null ? valor : pontos * 0.02);
}

/* ================================================================
   US01 — HISTÓRICO DE COLETAS
   ================================================================ */
async function carregarHistoricoColetas() {
    const usuarioId = obterUsuarioId();
    let historico = {
        totalPetKg: 0.0,
        coletas: []
    };

    try {
        const resposta = await fetch(`${ENDERECO_API}/coletas/usuario/${usuarioId}`, {
            headers: cabecalhosAutenticados()
        });
        if (tratarSessaoExpirada(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) historico = JSON.parse(texto);
        }
    } catch (_) { /* fallback gracioso */ }

    document.getElementById('total-pet-kg').textContent =
        `${Number(historico.totalPetKg || 0).toFixed(1).replace('.', ',')} kg`;

    const lista = document.getElementById('lista-coletas');
    lista.innerHTML = '';

    if (!historico.coletas || historico.coletas.length === 0) {
        lista.innerHTML = `
            <div class="estado-vazio">
                ${iconeSvg('recycle', 'icone-vazio icone-verde')}
                <p>Nenhuma coleta validada para este usuário ainda.</p>
            </div>`;
        return;
    }

    historico.coletas.forEach(coleta => {
        const dataFormatada = coleta.dataEntrega
            ? new Date(coleta.dataEntrega + 'T00:00:00').toLocaleDateString('pt-BR')
            : '—';
        const seloValidacao = coleta.validada === false
            ? `<span class="selo selo-pendente">${iconeSvg('clock', 'icone-inline')} Aguardando validação</span>`
            : `<span class="selo selo-verificado">${iconeSvg('patch-check', 'icone-verde icone-inline')} Validado no ponto de coleta</span>`;

        const linha = document.createElement('div');
        linha.className = 'linha-registro';
        linha.innerHTML = `
            <div class="info">
                <strong class="titulo-com-icone">${iconeSvg('recycle', 'icone-verde icone-inline')} PET entregue — ${textoSeguro(coleta.pontoColeta)}</strong>
                <div class="detalhe linha-detalhe-historico">
                    <span>${Number(coleta.pesoKg).toFixed(1).replace('.', ',')} kg &nbsp;·&nbsp; ${dataFormatada}</span>
                    ${seloValidacao}
                </div>
            </div>
            <div class="valor-positivo">
                +${coleta.pontosRecebidos} pts
                ${coleta.bonusRecebido > 0 ? `<span class="bonus-tag">+${coleta.bonusRecebido} bônus</span>` : ''}
            </div>`;
        lista.appendChild(linha);
    });
}

/* ================================================================
   SIMULADOR DE GANHOS (estimativa local — sem alteração de saldo)
   ================================================================ */
function abrirModalColeta() {
    const inputPeso = document.getElementById('input-peso-kg');
    if (inputPeso) inputPeso.value = '';
    atualizarPreviaColeta();
    document.getElementById('modal-coleta').classList.remove('oculto');
    if (inputPeso) inputPeso.focus();
}

function atualizarPreviaColeta() {
    const previa = document.getElementById('previa-pontos-coleta');
    if (!previa) return;

    const textoPeso = document.getElementById('input-peso-kg').value.trim();
    const pesoKg    = parseFloat(textoPeso);

    if (!textoPeso || !Number.isFinite(pesoKg) || pesoKg < 0.1) {
        previa.innerHTML = 'Informe o peso estimado em kg para simular seus pontos (<strong>1 kg = 50 pts</strong> · <strong>100 pts = R$ 2,00</strong>).';
        previa.classList.remove('previa-ativa', 'previa-erro');
        return;
    }

    if (pesoKg > 100) {
        previa.innerHTML = `${iconeSvg('exclamation-triangle', 'icone-erro icone-inline')} Cada entrega aceita no máximo <strong>100 kg</strong> por vez. Informe um valor até 100 kg para simular.`;
        previa.classList.remove('previa-ativa');
        previa.classList.add('previa-erro');
        return;
    }

    const pontosEstimados = Math.round(pesoKg * 50);
    const valorEstimado   = (pontosEstimados * 0.02).toFixed(2).replace('.', ',');
    const pesoFmt         = pesoKg.toLocaleString('pt-BR', { minimumFractionDigits: 1, maximumFractionDigits: 2 });

    previa.innerHTML = `
        <div class="previa-resultado-principal">
            ${iconeSvg('calculator', 'icone-verde icone-inline')}
            <span>Estimativa para <strong>${pesoFmt} kg</strong>: <strong>${contar(pontosEstimados, 'ponto', 'pontos')}</strong> (equiv. a <strong>R$ ${valorEstimado}</strong> em benefícios)</span>
        </div>
        <div class="previa-resultado-nota">
            Simulação ilustrativa — sujeita à validação presencial no ponto de coleta. Nenhum saldo é creditado aqui.
        </div>`;
    previa.classList.remove('previa-erro');
    previa.classList.add('previa-ativa');
}

function fecharModalColeta() {
    document.getElementById('modal-coleta').classList.add('oculto');
}

function irParaPontosDoSimulador() {
    fecharModalColeta();
    if (typeof mostrarPontos === 'function') {
        mostrarPontos();
    }
}

/* ================================================================
   US03 — CATÁLOGO DE BENEFÍCIOS
   ================================================================ */
async function carregarOfertas() {
    let ofertas = [];
    try {
        const resposta = await fetch(`${ENDERECO_API}/ofertas`);
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) {
                const listaBanco = JSON.parse(texto);
                if (Array.isArray(listaBanco)) ofertas = listaBanco;
            }
        }
    } catch (_) { /* fallback */ }

    const saldo = await carregarCarteira();
    if (saldo === undefined) return;

    const filtro = parceiroFiltrado;
    document.getElementById('filtro-parceiro').classList.toggle('oculto', !filtro);
    if (filtro) {
        document.getElementById('filtro-parceiro-texto').textContent = `Mostrando benefícios de ${filtro}.`;
        ofertas = ofertas.filter(o => String(o.parceiro).toLowerCase() === filtro.toLowerCase());
    }

    const grade = document.getElementById('grade-ofertas');
    grade.innerHTML = '';

    if (!ofertas.length) {
        grade.innerHTML = `<div class="estado-vazio">${iconeSvg('gift', 'icone-vazio icone-verde')}<p>Nenhuma oferta disponível no momento.</p></div>`;
        return;
    }

    ofertas.forEach(oferta => {
        const esgotada = oferta.estoque === 0;
        const isCashback = oferta.tipo === 'CASHBACK';

        const cartao = document.createElement('div');
        cartao.className = `cartao-item${esgotada ? ' esgotada' : ''}`;

        const seloTipo = isCashback
            ? '<span class="selo selo-cashback">Cashback</span>'
            : '<span class="selo selo-cupom">Cupom</span>';

        const infoEstoque = esgotada
            ? ''
            : (oferta.estoque <= 5
                ? `<div class="estoque-info estoque-baixo">${iconeSvg('exclamation-triangle', 'icone-alerta icone-inline')} Apenas ${contar(oferta.estoque, 'disponível', 'disponíveis')}</div>`
                : `<div class="estoque-info">${oferta.estoque} disponíveis</div>`);

        const hoje = new Date().toLocaleDateString('sv-SE'); // AAAA-MM-DD no fuso do navegador
        const aindaNaoComecou = Boolean(oferta.inicioValidade && oferta.inicioValidade > hoje);
        const faltam = Math.max(0, oferta.custoPontos - saldo);
        const indisponivel = esgotada || aindaNaoComecou || faltam > 0;
        const rotuloBotao = esgotada
            ? 'Esgotado'
            : (aindaNaoComecou
                ? `Começa em ${new Date(oferta.inicioValidade + 'T00:00:00').toLocaleDateString('pt-BR')}`
                : (faltam > 0 ? `Faltam ${contar(faltam, 'ponto', 'pontos')}` : 'Resgatar'));
        const beneficio = !isCashback
            ? ''
            : (oferta.percentualCashback != null
                ? `De volta: ${descreverCashback(null, oferta.percentualCashback, oferta.custoPontos)}`
                : `${descreverCashback(oferta.valorCashback, null, oferta.custoPontos)} de volta`);
        const validadeHtml = oferta.validade
            ? `<p class="parceiro">Válido até ${formatarDataCurta(oferta.validade)}</p>`
            : '';

        const descricaoHtml = oferta.descricao
            ? `<p class="descricao-oferta">${textoSeguro(oferta.descricao)}</p>`
            : '';

        cartao.innerHTML = `
            <div>
                <div class="cartao-item-topo">
                    ${seloTipo}
                    ${esgotada ? '<span class="selo selo-esgotada">Esgotado</span>' : ''}
                </div>
                <h3>${textoSeguro(oferta.titulo)}</h3>
                ${descricaoHtml}
                ${beneficio ? `<p class="parceiro"><strong>${beneficio}</strong></p>` : ''}
                <p class="parceiro">${iconeSvg('building', 'icone-verde icone-inline')} ${textoSeguro(oferta.parceiro)}</p>
                <div class="etiqueta-pontos">${oferta.custoPontos.toLocaleString('pt-BR')}<small> pontos</small></div>
                ${validadeHtml}
                ${infoEstoque}
                <p class="condicoes">${textoSeguro(oferta.condicoes)}</p>
            </div>
            <button class="botao-primario" ${indisponivel ? 'disabled' : ''}>
                ${rotuloBotao}
            </button>`;

        if (!indisponivel) {
            cartao.querySelector('button').onclick = () => abrirModalResgate(oferta);
        }
        grade.appendChild(cartao);
    });
}

/* ================================================================
   US03 — MODAL DE RESGATE
   ================================================================ */
function abrirModalResgate(oferta) {
    ofertaSelecionada = oferta;

    const textoCusto = `Você vai trocar ${oferta.custoPontos} pontos por "${oferta.titulo}".`;
    const textoCondicoes = oferta.condicoes ? ` ${oferta.condicoes}` : '';
    const textoCashback = oferta.tipo === 'CASHBACK'
        ? ` Cashback: ${descreverCashback(oferta.valorCashback, oferta.percentualCashback, oferta.custoPontos)}.`
        : '';
    const textoValidade = oferta.validade ? ` Válido até ${formatarDataCurta(oferta.validade)}.` : '';
    document.getElementById('texto-modal-resgate').textContent =
        textoCusto + textoCashback + textoValidade + textoCondicoes;

    const campoPix = document.getElementById('campo-pix-container');
    document.getElementById('input-chave-pix').value = '';
    if (oferta.tipo === 'CASHBACK') {
        campoPix.classList.remove('oculto');
    } else {
        campoPix.classList.add('oculto');
    }

    document.getElementById('modal-resgate').classList.remove('oculto');
    document.getElementById('botao-confirmar-resgate').onclick = confirmarResgate;
}

function fecharModalResgate() {
    document.getElementById('modal-resgate').classList.add('oculto');
    ofertaSelecionada = null;
}

async function confirmarResgate() {
    if (!ofertaSelecionada) return;
    const usuarioId = obterUsuarioId();
    const ofertaAtual = ofertaSelecionada;
    const chavePix = document.getElementById('input-chave-pix').value.trim();

    if (ofertaAtual.tipo === 'CASHBACK' && !chavePix) {
        exibirAviso('Informe a chave PIX para receber o cashback.', 'erro');
        return;
    }

    const botaoConfirmar = document.getElementById('botao-confirmar-resgate');
    botaoConfirmar.disabled = true; // evita resgate em dobro por clique repetido

    try {
        const resposta = await fetch(`${ENDERECO_API}/resgates`, {
            method:  'POST',
            headers: cabecalhosAutenticados({ 'Content-Type': 'application/json' }),
            body:    JSON.stringify({
                usuarioId,
                ofertaId:  ofertaAtual.id,
                tipo:      ofertaAtual.tipo || 'CUPOM',
                chavePix:  ofertaAtual.tipo === 'CASHBACK' ? chavePix : null
            })
        });

        if (tratarSessaoExpirada(resposta)) {
            fecharModalResgate();
            return;
        }

        const texto = await resposta.text();
        const dados = texto ? JSON.parse(texto) : null;

        if (resposta.ok && dados) {
            // A janela só fecha quando o servidor aceita: em caso de erro, nada é perdido
            fecharModalResgate();
            const isPix = dados.situacao === 'PAGAMENTO_PENDENTE';
            document.getElementById('descricao-comprovante').textContent = isPix
                ? 'Solicitação de cashback registrada. Aguardando confirmação do pagamento:'
                : 'Cupom disponível. Apresente o código abaixo na loja parceira:';

            document.getElementById('codigo-comprovante').textContent =
                dados.codigoComprovante || dados.situacao;

            document.getElementById('pontos-descontados-comprovante').textContent =
                `${ofertaAtual.custoPontos} pontos descontados · Novo saldo: ${dados.novoSaldo?.toLocaleString('pt-BR') ?? '—'} pts`;

            document.getElementById('modal-comprovante').classList.remove('oculto');
            exibirAviso('Resgate realizado com sucesso.', 'sucesso');
        } else {
            const msg = (dados && dados.mensagem) || 'Não foi possível concluir o resgate.';
            exibirAviso(msg, 'erro');
        }
    } catch (_) {
        exibirAviso('Não foi possível conectar ao servidor do Mandabaa.', 'erro');
    } finally {
        botaoConfirmar.disabled = false;
    }
}

function fecharModalComprovante() {
    document.getElementById('modal-comprovante').classList.add('oculto');
    carregarOfertas();
}

/* ================================================================
   US03 — HISTÓRICO DE RESGATES
   ================================================================ */
async function carregarMeusResgates() {
    const usuarioId = obterUsuarioId();
    let resgates = [];

    try {
        const resposta = await fetch(`${ENDERECO_API}/resgates/usuario/${usuarioId}`, {
            headers: cabecalhosAutenticados()
        });
        if (tratarSessaoExpirada(resposta)) return;
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) resgates = JSON.parse(texto);
        }
    } catch (_) { /* fallback */ }

    const lista = document.getElementById('lista-resgates');
    lista.innerHTML = '';

    if (!resgates.length) {
        lista.innerHTML = `
            <div class="estado-vazio">
                ${iconeSvg('ticket-perforated', 'icone-vazio icone-verde')}
                <p>Você ainda não resgatou nenhum benefício nesta conta.</p>
            </div>`;
        return;
    }

    resgates.forEach(item => {
        const { classeSelo, rotuloSelo, icone, dica } = mapearSituacao(item.situacao);
        const valorCashbackTxt = item.tipo === 'CASHBACK'
            ? ` &nbsp;·&nbsp; Cashback: <strong>${descreverCashback(item.valorCashback, item.percentualCashback, item.pontosDescontados)}</strong>`
            : '';
        const dataResgate = item.criadoEm
            ? ` &nbsp;·&nbsp; Resgatado em ${new Date(item.criadoEm).toLocaleDateString('pt-BR')}`
            : '';
        const prazo = item.tipo !== 'CASHBACK' && item.validade && item.situacao !== 'UTILIZADO'
            ? ` &nbsp;·&nbsp; <strong>Válido até ${formatarDataCurta(item.validade)}</strong>`
            : '';
        const pixTxt = (item.tipo === 'CASHBACK' && item.formaRecebimento)
            ? ` &nbsp;·&nbsp; PIX: <code>${textoSeguro(item.formaRecebimento)}</code>`
            : '';

        const linha = document.createElement('div');
        linha.className = 'linha-registro';
        linha.innerHTML = `
            <div class="info">
                <strong class="titulo-com-icone">${iconeSvg(icone, 'icone-verde icone-inline')} ${textoSeguro(item.tituloOferta || 'Benefício resgatado')}</strong>
                <div class="detalhe">
                    ${item.parceiro ? `${textoSeguro(item.parceiro)} &nbsp;·&nbsp; ` : ''}
                    Código: <code>${textoSeguro(item.codigoComprovante || '—')}</code>
                    &nbsp;·&nbsp; ${item.pontosDescontados} pts descontados${valorCashbackTxt}${dataResgate}${prazo}${pixTxt}
                </div>
                ${dica ? `<div class="dica-status-resgate">${dica}</div>` : ''}
            </div>
            <span class="selo ${classeSelo}">${rotuloSelo}</span>`;
        lista.appendChild(linha);
    });
}

function mapearSituacao(situacao) {
    const mapa = {
        'DISPONIVEL':          { classeSelo: 'selo-disponivel', rotuloSelo: 'Disponível',         icone: 'tag',       dica: 'Apresente este código no caixa da loja parceira para validar seu desconto.' },
        'UTILIZADO':           { classeSelo: 'selo-expirado',   rotuloSelo: 'Utilizado',          icone: 'tag',       dica: 'Cupom já validado no caixa da loja parceira.' },
        'EXPIRADO':            { classeSelo: 'selo-expirado',   rotuloSelo: 'Expirado',           icone: 'tag',       dica: 'Prazo de validade encerrado.' },
        'PAGAMENTO_PENDENTE':  { classeSelo: 'selo-pendente',   rotuloSelo: 'Pagamento pendente', icone: 'cash-coin', dica: 'Solicitação registrada. Aguardando confirmação do PIX pela equipe ou parceiro.' },
        'PAGAMENTO_CONFIRMADO':{ classeSelo: 'selo-disponivel', rotuloSelo: 'Pago',               icone: 'cash-coin', dica: 'Transferência PIX confirmada.' }
    };
    return mapa[situacao] || { classeSelo: 'selo-expirado', rotuloSelo: situacao, icone: 'ticket-perforated', dica: '' };
}

/* ================================================================
   EMPRESAS PARCEIRAS (Visualização do Cidadão)
   ================================================================ */
async function carregarEmpresasParceiras() {
    const grade = document.getElementById('grade-empresas');
    grade.innerHTML = `<div class="estado-vazio">${iconeSvg('clock', 'icone-vazio icone-verde')}<p>Carregando parceiros...</p></div>`;

    let empresas = [];
    try {
        const resposta = await fetch(`${ENDERECO_API}/empresas`);
        if (resposta.ok) {
            const texto = await resposta.text();
            if (texto) empresas = JSON.parse(texto);
        }
    } catch (_) { /* fallback */ }

    if (!empresas.length) {
        grade.innerHTML = `<div class="estado-vazio">${iconeSvg('building', 'icone-vazio icone-verde')}<p>Nenhuma empresa parceira cadastrada ainda.</p></div>`;
        return;
    }

    grade.innerHTML = '';
    empresas.forEach(emp => {
        const ofertasAtivas = emp.totalOfertasDisponiveis ?? 0;
        const petKg = Number(emp.totalPetViabilizadoKg ?? 0).toFixed(1).replace('.', ',');

        const cartao = document.createElement('div');
        cartao.className = 'cartao-item';
        // "Ativa" só para quem já oferece benefício ou já viabilizou PET
        const ativa = ofertasAtivas > 0 || Number(emp.totalPetViabilizadoKg ?? 0) > 0;
        cartao.innerHTML = `
            <div>
                <div class="cartao-item-topo">
                    <span class="selo ${ativa ? 'selo-disponivel' : 'selo-expirado'}">${ativa ? 'Parceira ativa' : 'Parceira cadastrada'}</span>
                    <span class="selo-ramo">${textoSeguro(emp.ramoAtuacao || 'Varejo')}</span>
                </div>
                <h3 style="margin-top:0.5rem;">${textoSeguro(emp.nomeFantasia)}</h3>
                <p class="condicoes" style="color:var(--texto-medio); margin-top:0.4rem;">${textoSeguro(emp.descricao || 'Empresa comprometida com a economia circular e redução de resíduos plásticos.')}</p>
                <div class="metricas-empresa-card">
                    <span>${iconeSvg('gift', 'icone-verde icone-inline')} <strong>${ofertasAtivas}</strong> ${ofertasAtivas === 1 ? 'benefício disponível' : 'benefícios disponíveis'}</span>
                    <span>${iconeSvg('recycle', 'icone-verde icone-inline')} <strong>${petKg} kg</strong> de PET viabilizados</span>
                </div>
            </div>
            <button class="botao-secundario" style="margin-top:1rem;" ${ofertasAtivas ? '' : 'disabled'}>
                ${ofertasAtivas ? 'Ver benefícios desta empresa' : 'Sem benefícios no momento'}
            </button>
        `;
        cartao.querySelector('button').onclick = () => mostrarAba('beneficios', emp.nomeFantasia);
        grade.appendChild(cartao);
    });
}

/* ================================================================
   AVISO FLUTUANTE
   ================================================================ */
let avisoTimer = null;
function exibirAviso(mensagem, tipo) {
    const aviso = document.getElementById('aviso-flutuante');
    aviso.textContent = mensagem;
    aviso.className = `aviso-flutuante ${tipo}`;
    if (avisoTimer) clearTimeout(avisoTimer);
    avisoTimer = setTimeout(() => {
        aviso.className = 'aviso-flutuante oculto';
    }, 4000);
}

/* ================================================================
   INICIALIZAÇÃO
   ================================================================ */
document.addEventListener('DOMContentLoaded', () => {
    aplicarEstadoSessao();
});

/* Textos cadastrados por empresas nunca são interpretados como HTML. */
function textoSeguro(texto) {
    return String(texto ?? '').replace(/[&<>"']/g,
        c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}
