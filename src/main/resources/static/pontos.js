/*
 * US02 — Busca de Pontos de Coleta Próximos
 * Usa ENDERECO_API e obterUsuarioLogado() definidos em script.js.
 * Não há dados de exemplo: se o servidor falhar, a tela informa o erro.
 */

/* Centro de Rio Tinto (Campus IV), usado apenas pelo botão de demonstração. */
const LOCALIZACAO_DE_EXEMPLO = { latitude: -6.8028, longitude: -35.0778 };

/* Evita que a resposta de uma busca antiga sobrescreva a mais recente. */
let buscaAtual = 0;

function mostrarPontos() {
    document.getElementById('secao-visitante').classList.add('oculto');
    document.getElementById('secao-logado').classList.add('oculto');
    document.getElementById('secao-pontos').classList.remove('oculto');
    document.querySelectorAll('.botao-aba').forEach(b => b.classList.remove('ativa'));
}

/* Chamada por script.js quando o usuário navega para outra tela. */
function fecharPontos() {
    const secao = document.getElementById('secao-pontos');
    if (secao.classList.contains('oculto')) return;
    secao.classList.add('oculto');
    const destino = obterUsuarioLogado() ? 'secao-logado' : 'secao-visitante';
    document.getElementById(destino).classList.remove('oculto');
}

function usarMinhaLocalizacao() {
    if (!navigator.geolocation) {
        orientarBuscaManual('Seu navegador não oferece localização. Pesquise por bairro, cidade ou CEP.');
        return;
    }

    const pedido = ++buscaAtual;
    mostrarMensagemPontos('Obtendo sua localização...', 'info');
    limparResultados();

    navigator.geolocation.getCurrentPosition(
        posicao => {
            if (pedido !== buscaAtual) return;
            buscarProximos(posicao.coords.latitude, posicao.coords.longitude);
        },
        erro => {
            if (pedido !== buscaAtual) return;
            const motivo = erro.code === erro.PERMISSION_DENIED
                ? 'Permissão de localização negada.'
                : 'Localização indisponível no momento.';
            orientarBuscaManual(`${motivo} Pesquise por bairro, cidade ou CEP.`);
        },
        { timeout: 10000 }
    );
}

function usarLocalizacaoDeExemplo() {
    buscarProximos(LOCALIZACAO_DE_EXEMPLO.latitude, LOCALIZACAO_DE_EXEMPLO.longitude);
}

function orientarBuscaManual(mensagem) {
    limparResultados();
    mostrarMensagemPontos(mensagem, 'erro');
    document.getElementById('input-termo-pontos').focus();
}

function buscarProximos(latitude, longitude) {
    const parametros = new URLSearchParams({ latitude, longitude });
    consultarPontos(
        `${ENDERECO_API}/pontos/proximos?${parametros}`,
        'Nenhum ponto de coleta num raio de 10 km. Tente pesquisar por bairro, cidade ou CEP.'
    );
}

function pesquisarPorLocalidade(evento) {
    evento.preventDefault();
    const termo = document.getElementById('input-termo-pontos').value.trim();
    if (termo.length < 2) {
        orientarBuscaManual('Informe um bairro, cidade ou CEP com pelo menos 2 caracteres.');
        return;
    }
    consultarPontos(
        `${ENDERECO_API}/pontos/busca?${new URLSearchParams({ termo })}`,
        `Nenhum ponto de coleta encontrado para "${termo}".`
    );
}

async function consultarPontos(url, mensagemSemResultado) {
    const pedido = ++buscaAtual;
    limparResultados();
    mostrarMensagemPontos('Buscando pontos de coleta...', 'info');

    try {
        const resposta = await fetch(url);
        const dados = await resposta.json();
        if (pedido !== buscaAtual) return;

        if (!resposta.ok) {
            mostrarMensagemPontos(dados.mensagem || 'Não foi possível buscar os pontos.', 'erro');
        } else if (dados.length === 0) {
            mostrarMensagemPontos(mensagemSemResultado, 'info');
        } else {
            mostrarMensagemPontos(`${dados.length} ponto(s) encontrado(s).`, 'info');
            const lista = document.getElementById('lista-pontos');
            dados.forEach(ponto => lista.appendChild(criarCartaoDoPonto(ponto)));
        }
    } catch (_) {
        if (pedido !== buscaAtual) return;
        mostrarMensagemPontos('Não foi possível conectar ao servidor. Tente novamente.', 'erro');
    }
}

function mostrarMensagemPontos(texto, tipo) {
    const caixa = document.getElementById('mensagem-pontos');
    caixa.textContent = texto;
    caixa.className = `mensagem-pontos ${tipo}`;
}

function limparResultados() {
    document.getElementById('lista-pontos').replaceChildren();
}

/* Monta o cartão usando textContent, para que os dados nunca sejam interpretados como HTML. */
function criarCartaoDoPonto(ponto) {
    const cartao = elemento('article', 'cartao-ponto');

    const topo = elemento('div', 'ponto-topo');
    const titulo = elemento('h3', 'ponto-titulo-clicavel');
    const botaoTitulo = elemento('button', 'botao-titulo-ponto', ponto.nome);
    botaoTitulo.type = 'button';
    botaoTitulo.title = 'Clique para ver ou ocultar os detalhes de verificação (US08)';
    botaoTitulo.setAttribute('aria-expanded', 'false');
    titulo.appendChild(botaoTitulo);
    topo.appendChild(titulo);

    if (ponto.distanciaKm !== null) {
        topo.appendChild(elemento('span', 'ponto-distancia', `${String(ponto.distanciaKm).replace('.', ',')} km`));
    }
    cartao.appendChild(topo);

    const selos = elemento('div', 'ponto-selos');
    const status = {
        ABERTO: ['Aberto agora', 'selo-disponivel'],
        FECHADO: ['Fechado agora', 'selo-esgotada'],
        INDISPONIVEL: ['Funcionamento indisponível', 'selo-expirado']
    }[ponto.statusFuncionamento];
    selos.appendChild(elemento('span', `selo ${status[1]}`, status[0]));
    selos.appendChild(ponto.verificado
        ? elemento('span', 'selo selo-verificado', `Verificado em ${formatarData(ponto.dataVerificacao)}`)
        : elemento('span', 'selo selo-expirado', 'Não verificado'));
    if (ponto.dadosDesatualizados) {
        selos.appendChild(elemento('span', 'selo selo-pendente', 'Dados desatualizados'));
    }
    cartao.appendChild(selos);

    const local = [ponto.endereco, ponto.bairro, ponto.cidade, ponto.cep].filter(Boolean).join(' · ');
    cartao.appendChild(linhaDeDado('Endereço', local));
    cartao.appendChild(linhaDeDado('Horário', ponto.horarioFuncionamento));
    cartao.appendChild(linhaDeDado('Recebimento', ponto.condicoesRecebimento));
    cartao.appendChild(linhaDeDado('Limite', ponto.limiteEntrega));
    cartao.appendChild(linhaDeDado('Origem dos dados', ponto.origemDados));
    cartao.appendChild(linhaDeDado('Atualizado em',
        ponto.dataAtualizacao ? formatarData(ponto.dataAtualizacao) : 'Indisponível'));

    const acoesPonto = elemento('div', 'ponto-acoes');
    const rota = elemento('a', 'botao-rota');
    rota.appendChild(criarIconeSvg('compass', 'icone-verde icone-inline'));
    rota.appendChild(document.createTextNode(' Como chegar'));
    rota.href = ponto.linkRota;
    rota.target = '_blank';
    rota.rel = 'noopener noreferrer';
    acoesPonto.appendChild(rota);

    const textoAbrir = ponto.verificado
        ? 'Ver detalhes da verificação (US08)'
        : 'Ver situação cadastral (US08)';
    const textoFechar = ponto.verificado
        ? 'Ocultar detalhes da verificação (US08)'
        : 'Ocultar situação cadastral (US08)';

    const preencherBotaoDetalhes = (botao, aberto) => {
        botao.replaceChildren(
            criarIconeSvg(ponto.verificado ? 'shield-check' : 'info-circle', 'icone-inline'),
            document.createTextNode(` ${aberto ? textoFechar : textoAbrir} `),
            criarIconeSvg(aberto ? 'chevron-up' : 'chevron-down', 'icone-inline icone-chevron')
        );
    };

    const botaoDetalhes = elemento('button', 'botao-detalhes-us08');
    botaoDetalhes.type = 'button';
    botaoDetalhes.setAttribute('aria-expanded', 'false');
    preencherBotaoDetalhes(botaoDetalhes, false);
    acoesPonto.appendChild(botaoDetalhes);
    cartao.appendChild(acoesPonto);

    // US08: Informações detalhadas de verificação do ponto (expansível ao clicar no nome ou botão)
    const blocoVerif = elemento('div', `bloco-verificacao oculto ${ponto.verificado && !ponto.dadosDesatualizados ? '' : 'alerta'}`);
    const tituloVerif = elemento('h4', 'titulo-com-icone');
    tituloVerif.appendChild(criarIconeSvg(
        ponto.verificado ? 'shield-check' : 'info-circle',
        ponto.verificado ? 'icone-verde icone-inline' : 'icone-alerta icone-inline'
    ));
    tituloVerif.appendChild(document.createTextNode(
        ponto.verificado ? ' Auditoria e Verificação Técnica (US08)' : ' Situação Cadastral (US08)'
    ));
    blocoVerif.appendChild(tituloVerif);

    if (ponto.significadoVerificacao) {
        blocoVerif.appendChild(linhaDeDado('Situação', ponto.significadoVerificacao));
    }
    if (ponto.itensVerificados && ponto.itensVerificados !== 'Indisponível') {
        blocoVerif.appendChild(linhaDeDado('Itens auditados', ponto.itensVerificados));
    }
    if (ponto.responsavelVerificacao && ponto.responsavelVerificacao !== 'Indisponível') {
        blocoVerif.appendChild(linhaDeDado('Responsável', ponto.responsavelVerificacao));
    }
    if (ponto.canalContato && ponto.canalContato !== 'Indisponível') {
        const sinalizar = elemento('a', 'link-denuncia');
        sinalizar.appendChild(criarIconeSvg('envelope', 'icone-verde icone-inline'));
        sinalizar.appendChild(document.createTextNode(` Sinalizar erro ou divergência (${ponto.canalContato})`));
        const assunto = encodeURIComponent(`Informação incorreta no ponto: ${ponto.nome}`);
        sinalizar.href = `mailto:${ponto.canalContato}?subject=${assunto}`;
        blocoVerif.appendChild(sinalizar);
    }
    blocoVerif.appendChild(elemento('p', 'nota-verificacao',
        'A verificação registra o que foi conferido naquela data. Não é garantia de ausência de problemas.'));
    cartao.appendChild(blocoVerif);

    const alternarDetalhes = () => {
        const abriu = !blocoVerif.classList.toggle('oculto');
        preencherBotaoDetalhes(botaoDetalhes, abriu);
        botaoDetalhes.setAttribute('aria-expanded', String(abriu));
        botaoTitulo.setAttribute('aria-expanded', String(abriu));
        cartao.classList.toggle('cartao-ponto-aberto', abriu);
    };

    botaoTitulo.addEventListener('click', alternarDetalhes);
    botaoDetalhes.addEventListener('click', alternarDetalhes);

    return cartao;
}

function elemento(tag, classe, texto) {
    const novo = document.createElement(tag);
    if (classe) novo.className = classe;
    if (texto !== undefined) novo.textContent = texto;
    return novo;
}

function linhaDeDado(rotulo, valor) {
    const linha = elemento('p', 'ponto-dado');
    linha.appendChild(elemento('strong', '', `${rotulo}: `));
    linha.appendChild(document.createTextNode(valor));
    return linha;
}

function formatarData(dataIso) {
    return new Date(`${dataIso}T00:00:00`).toLocaleDateString('pt-BR');
}
