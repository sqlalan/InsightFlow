import axios from 'axios'
import { getSession, saveSession, clearSession } from './session'

/**
 * Cliente HTTP único do projeto.
 *
 * A URL da API vem de VITE_API_URL: em desenvolvimento aponta para o Spring Boot
 * local, em produção para o serviço publicado na Azure. Nada de domínio fixo no
 * código — é o mesmo motivo pelo qual o CORS do Back-end lê a origem de variável
 * de ambiente.
 */
const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  // O envio espera o Python tratar e gravar o lote. No plano grátis da Azure o
  // servidor "dorme" e o primeiro pedido demora mais.
  timeout: 300_000,
})

api.interceptors.request.use((config) => {
  const session = getSession()
  if (session) config.headers.Authorization = `Bearer ${session.token}`
  return config
})

export async function entrar(email, password, remember) {
  const { data } = await api.post('/api/auth/login', { email, password, remember })
  saveSession(data, remember)
  return data
}

/** Pedido de conta: não faz login, a conta só entra depois que o admin aprovar. */
export function cadastrar(nome, email, password) {
  return api.post('/api/auth/cadastro', { nome, email, password }).then((resposta) => resposta.data)
}

export async function sair() {
  try {
    await api.post('/api/auth/logout')
  } finally {
    clearSession()
  }
}

/** Mensagens para os casos em que a resposta não traz corpo de erro. */
const MENSAGENS_POR_STATUS = {
  0: 'Não foi possível falar com o servidor. Verifique sua conexão.',
  404: 'Recurso não encontrado.',
  413: 'A planilha passou do limite de 10 MB.',
  500: 'O servidor encontrou um erro inesperado. Tente novamente em instantes.',
  503: 'O serviço de análise está indisponível no momento.',
}

/**
 * Erro já traduzido para a tela: o componente exibe `mensagem` e, quando existe,
 * a lista `detalhes` (ex.: quais colunas faltaram na planilha).
 */
export class ErroDaApi extends Error {
  constructor(mensagem, { status = 0, codigo = null, detalhes = [], indice = null } = {}) {
    super(mensagem)
    this.name = 'ErroDaApi'
    this.status = status
    this.codigo = codigo
    this.detalhes = detalhes
    // Posição na lista enviada para /api/clientes/validar que o Java recusou.
    this.indice = indice
  }
}

api.interceptors.response.use(
  (resposta) => resposta,
  (erro) => {
    if (axios.isCancel(erro) || erro.code === 'ECONNABORTED') {
      return Promise.reject(
        new ErroDaApi('O processamento demorou mais do que o esperado e foi interrompido.'),
      )
    }

    const status = erro.response?.status ?? 0
    if (status === 401 && !erro.config?.url?.endsWith('/auth/login')) {
      clearSession()
      if (window.location.pathname !== '/login') window.location.assign('/login')
    }
    const corpo = erro.response?.data
    // Dois formatos de erro: o padrão da API traz a lista em `detalhes`; o da
    // validação da aula 10 ({ mensagem, campo, erro }) traz o problema em `erro`.
    const detalhes = corpo?.detalhes ?? (corpo?.erro ? [corpo.erro] : [])

    return Promise.reject(
      new ErroDaApi(
        corpo?.mensagem ?? MENSAGENS_POR_STATUS[status] ?? 'Não foi possível concluir a operação.',
        { status, codigo: corpo?.erro ?? null, detalhes, indice: corpo?.indice ?? null },
      ),
    )
  },
)

/**
 * Manda as linhas válidas em JSON para o Spring Boot validar de novo (DTO +
 * Service). Devolve a mesma lista já padronizada pelo Java; nada é gravado.
 */
export function validarClientes(clientes) {
  return api.post('/api/clientes/validar', clientes).then((resposta) => resposta.data)
}

/**
 * Envia o lote: { arquivoNome, recebidas, invalidas, linhas }. O Spring valida de
 * novo e repassa ao Python, que limpa, calcula e grava no banco. Devolve o
 * resumo do que foi gravado (loteId, clientes, contratos...).
 */
export function enviarValidadas(lote) {
  return api.post('/api/uploads/validadas', lote).then((resposta) => resposta.data)
}

/**
 * Gráficos de uma planilha: { lote, geradoEm, estatisticas }. "estatisticas" é o
 * JSON que o Python gravou no banco. Sem loteId, o Spring devolve o último lote
 * processado.
 */
export function buscarDashboard(loteId) {
  return api.get('/api/dashboard', { params: { loteId } }).then((resposta) => resposta.data)
}

/** Últimos lotes enviados, para a caixa de escolha do dashboard. */
export function listarLotes() {
  return api.get('/api/dashboard/lotes').then((resposta) => resposta.data)
}

export function buscarInsights() {
  return api.get('/api/insights').then((resposta) => resposta.data)
}

/** Histórico de uploads e execuções do módulo de análise. */
export function buscarTelemetria() {
  return api.get('/api/telemetria').then((resposta) => resposta.data)
}

export function listarClientes(segmento) {
  return api
    .get('/api/clientes', { params: segmento ? { segmento } : {} })
    .then((resposta) => resposta.data)
}

export function criarCliente(cliente) {
  return api.post('/api/clientes', cliente).then((resposta) => resposta.data)
}

export function atualizarCliente(id, cliente) {
  return api.put(`/api/clientes/${id}`, cliente).then((resposta) => resposta.data)
}

export function reclassificarCliente(id, nivel) {
  return api.patch(`/api/clientes/${id}/nivel`, { nivel }).then((resposta) => resposta.data)
}

export function removerCliente(id) {
  return api.delete(`/api/clientes/${id}`).then(() => true)
}

/** Só o admin: todas as contas, com perfil e status. */
export function listarUsuarios() {
  return api.get('/api/usuarios').then((resposta) => resposta.data)
}

/** Só o admin: 'ATIVO' aprova ou desbloqueia, 'BLOQUEADO' recusa ou tira o acesso. */
export function alterarStatusUsuario(id, status) {
  return api.patch(`/api/usuarios/${id}/status`, { status }).then((resposta) => resposta.data)
}

export default api
