<script setup>
// DashboardView.vue — gráficos com os números que o Python calculou e GRAVOU NO BANCO.
// Caminho do dado: banco (estatistica_lote) -> Spring GET /api/dashboard -> esta tela -> Chart.js.
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import PainelNav from '../components/layout/PainelNav.vue'
import BaseChart from '../components/dashboard/BaseChart.vue'
import CardIndicador from '../components/dashboard/CardIndicador.vue'
import PainelGrafico from '../components/dashboard/PainelGrafico.vue'
import StatusBadge from '../components/dashboard/StatusBadge.vue'
import TabelaClientes from '../components/dashboard/TabelaClientes.vue'
import { buscarDashboard, listarClientes, listarLotes } from '../services/api'
import { clientesSimulados, dashboardSimulado } from '../services/dadosSimulados'

const dashboard = ref(null) // { lote, geradoEm, estatisticas } de GET /api/dashboard
const lotes = ref([]) // últimos envios, para a caixa de escolha
const clientes = ref([]) // carteira atual (tabela editável, vem de /api/clientes)
const escolhido = ref('') // id do lote escolhido ('' = o último processado)
const carregando = ref(true)
const erro = ref('')
const semDados = ref('') // 404: nenhuma planilha processada ainda
const simulado = ref(false)

// Atalhos: "d" é o JSON do Python; cada gráfico lê uma lista dele.
const lote = computed(() => dashboard.value?.lote)
const d = computed(() => dashboard.value?.estatisticas)
const seg = computed(() => d.value?.porSegmento ?? [])
const niv = computed(() => d.value?.porNivel ?? [])
const con = computed(() => d.value?.porConsultor ?? [])
const ser = computed(() => d.value?.porServico ?? [])
const mes = computed(() => d.value?.porMes ?? [])
const top = computed(() => d.value?.topClientes ?? [])

const moeda = (n) =>
  n == null ? '—' : Number(n).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })
const dataHora = (iso) => (iso ? new Date(iso).toLocaleString('pt-BR') : '—')
const mesAno = (aaaaMm) => `${aaaaMm.slice(5)}/${aaaaMm.slice(0, 4)}` // "2025-03" -> "03/2025"

/** Só os gráficos: usada ao abrir a tela e ao trocar de lote. */
async function carregarGraficos() {
  semDados.value = ''
  try {
    dashboard.value = await buscarDashboard(escolhido.value || undefined)
  } catch (falha) {
    if (falha.status !== 404) throw falha
    dashboard.value = null
    semDados.value = falha.message // "Nenhuma planilha foi processada ainda..."
  }
}

async function carregar() {
  carregando.value = true
  erro.value = ''
  simulado.value = false
  try {
    const [listaLotes, listaClientes] = await Promise.all([listarLotes(), listarClientes()])
    lotes.value = listaLotes
    clientes.value = listaClientes
    await carregarGraficos()
  } catch (falha) {
    // status 0 = servidor fora do ar: mostra dados simulados em vez de tela vazia
    if (falha.status === 0) {
      dashboard.value = dashboardSimulado
      clientes.value = clientesSimulados
      lotes.value = []
      simulado.value = true
    } else {
      erro.value = falha.message
    }
  } finally {
    carregando.value = false
  }
}

async function trocarLote() {
  carregando.value = true
  erro.value = ''
  try {
    await carregarGraficos()
  } catch (falha) {
    erro.value = falha.message
  } finally {
    carregando.value = false
  }
}

/** Depois de editar um cliente na tabela, só a carteira muda: os gráficos são da planilha. */
async function recarregarClientes() {
  clientes.value = await listarClientes()
}

onMounted(carregar)
</script>

<template>
  <div class="min-h-dvh bg-ink-950 lg:pl-64">
    <PainelNav />

    <main class="mx-auto max-w-7xl px-5 py-10 lg:px-8">
      <div class="flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
        <div>
          <h1 class="text-2xl font-semibold text-white sm:text-3xl">Dashboard da carteira</h1>
          <p v-if="lote" class="mt-2 flex flex-wrap items-center gap-2 text-sm text-mist-400">
            Lote {{ lote.id }} · {{ lote.arquivoNome }} · enviado em {{ dataHora(lote.enviadoEm) }}
            <StatusBadge :status="lote.status" />
          </p>
          <p v-else class="mt-2 text-sm text-mist-400">Gráficos da última planilha processada.</p>
        </div>

        <div class="flex items-end gap-3">
          <label v-if="lotes.length" class="flex flex-col gap-1 text-xs text-mist-500">
            Planilha (lote)
            <select
              v-model="escolhido"
              class="rounded-lg border border-white/10 bg-ink-900 px-3 py-2 text-sm text-mist-200"
              @change="trocarLote"
            >
              <option value="">Última processada</option>
              <option v-for="item in lotes" :key="item.id" :value="item.id">
                #{{ item.id }} · {{ item.arquivoNome }} · {{ item.status }}
              </option>
            </select>
          </label>
          <button
            type="button"
            :aria-busy="carregando"
            class="rounded-lg border border-white/10 px-4 py-2 text-sm font-medium text-mist-200 transition hover:bg-white/5 hover:text-white"
            :disabled="carregando"
            @click="carregar"
          >
            {{ carregando ? 'Atualizando...' : 'Atualizar' }}
          </button>
        </div>
      </div>

      <div
        v-if="simulado"
        role="status"
        class="mt-6 rounded-xl border border-signal-500/30 bg-signal-500/10 px-5 py-4"
      >
        <p class="text-sm font-medium text-signal-400">Exibindo dados simulados</p>
        <p class="mt-1 text-xs text-mist-400">
          A API não está no ar. Os números abaixo são fictícios, só para demonstrar a tela.
        </p>
      </div>

      <div
        v-if="erro"
        role="alert"
        class="mt-6 rounded-xl border border-red-500/30 bg-red-500/10 px-5 py-4"
      >
        <p class="text-sm font-medium text-red-200">{{ erro }}</p>
        <p class="mt-1 text-xs text-red-200/70">Clique em Atualizar para tentar de novo.</p>
      </div>

      <div
        v-else-if="semDados"
        role="status"
        class="mt-6 rounded-xl border border-white/10 bg-ink-900/60 px-5 py-4 text-sm text-mist-300"
      >
        {{ semDados }}
        <RouterLink to="/upload" class="font-medium text-flow-300 underline">Enviar planilha</RouterLink>
      </div>

      <!-- O Python gravou ERRO neste lote: mostra o motivo que ele deixou no banco. -->
      <div
        v-else-if="lote?.status === 'ERRO'"
        role="alert"
        class="mt-6 rounded-xl border border-red-500/30 bg-red-500/10 px-5 py-4"
      >
        <p class="text-sm font-medium text-red-200">O Python não conseguiu processar este lote.</p>
        <p class="mt-1 text-xs text-red-200/80">{{ lote.mensagem }}</p>
      </div>

      <template v-if="d">
        <section class="mt-8 grid gap-4 sm:grid-cols-2 lg:grid-cols-3 2xl:grid-cols-5">
          <CardIndicador rotulo="Clientes" :valor="d.resumo.totalClientes" :carregando="carregando" />
          <CardIndicador
            rotulo="Faturamento total"
            formato="moeda"
            :valor="d.resumo.faturamentoTotal"
            :carregando="carregando"
          />
          <CardIndicador rotulo="Média" formato="moeda" :valor="d.resumo.media" :carregando="carregando" />
          <CardIndicador
            rotulo="Mediana"
            formato="moeda"
            :valor="d.resumo.mediana"
            apoio="Valor do meio: descreve melhor o cliente típico"
            :carregando="carregando"
          />
          <CardIndicador
            rotulo="Desvio padrão"
            formato="moeda"
            :valor="d.resumo.desvioPadrao"
            apoio="Quanto os valores se espalham em torno da média"
            :carregando="carregando"
          />
        </section>

        <!-- Cada gráfico pega UMA lista do JSON e separa em nomes (rótulos) e números (valores). -->
        <section class="mt-6 grid gap-4 lg:grid-cols-2">
          <PainelGrafico titulo="Clientes por segmento" descricao="Onde a carteira está concentrada" :vazio="!seg.length">
            <BaseChart tipo="bar" titulo="Clientes" :rotulos="seg.map((x) => x.segmento)" :valores="seg.map((x) => x.clientes)" />
          </PainelGrafico>
          <PainelGrafico titulo="Clientes por nível" descricao="Classificação A, B e C" :vazio="!niv.length">
            <BaseChart tipo="doughnut" titulo="Clientes" :rotulos="niv.map((x) => 'Nível ' + x.nivel)" :valores="niv.map((x) => x.clientes)" />
          </PainelGrafico>
          <PainelGrafico titulo="Faturamento por consultor" descricao="Soma do faturamento anual da carteira de cada um" :vazio="!con.length">
            <BaseChart tipo="bar" horizontal moeda titulo="Faturamento" :rotulos="con.map((x) => x.consultor)" :valores="con.map((x) => x.faturamentoTotal)" />
          </PainelGrafico>
          <PainelGrafico titulo="Serviços mais contratados" descricao="Número de contratos por serviço" :vazio="!ser.length">
            <BaseChart tipo="bar" horizontal titulo="Contratos" :rotulos="ser.map((x) => x.servico)" :valores="ser.map((x) => x.contratos)" />
          </PainelGrafico>
          <div class="lg:col-span-2">
            <PainelGrafico titulo="Contratações por mês" descricao="Clientes por mês de contratação" :vazio="!mes.length">
              <BaseChart tipo="line" titulo="Clientes" :rotulos="mes.map((x) => mesAno(x.mes))" :valores="mes.map((x) => x.clientes)" />
            </PainelGrafico>
          </div>
        </section>

        <section class="mt-6 grid gap-4 lg:grid-cols-3">
          <div class="overflow-x-auto rounded-2xl border border-white/10 bg-ink-900/60 lg:col-span-2">
            <header class="px-5 pt-5 sm:px-6 sm:pt-6">
              <h3 class="text-sm font-semibold text-white">Maiores clientes</h3>
              <p class="mt-0.5 text-xs text-mist-500">Os 5 maiores faturamentos da planilha</p>
            </header>
            <table class="mt-4 w-full min-w-[36rem] text-left text-sm">
              <thead class="text-xs uppercase tracking-wide text-mist-500">
                <tr>
                  <th class="px-5 py-3">Código</th>
                  <th class="px-5 py-3">Cliente</th>
                  <th class="px-5 py-3">Segmento</th>
                  <th class="px-5 py-3">Nível</th>
                  <th class="px-5 py-3 text-right">Faturamento anual</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="c in top" :key="c.codigo" class="border-t border-white/5 text-mist-200">
                  <td class="px-5 py-3 tabular-nums">{{ c.codigo }}</td>
                  <td class="px-5 py-3">{{ c.nome ?? '—' }}</td>
                  <td class="px-5 py-3">{{ c.segmento }}</td>
                  <td class="px-5 py-3">{{ c.nivel }}</td>
                  <td class="px-5 py-3 text-right tabular-nums">{{ moeda(c.faturamento) }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <section class="rounded-2xl border border-white/10 bg-ink-900/60 p-5 sm:p-6">
            <h3 class="text-sm font-semibold text-white">O que os dados mostram</h3>
            <p class="mt-0.5 text-xs text-mist-500">Frases escritas pelo Python (insights.py)</p>
            <ul class="mt-4 space-y-3 text-sm leading-relaxed text-mist-300">
              <li v-for="frase in d.insights ?? []" :key="frase" class="rounded-lg bg-white/5 px-3 py-2">
                {{ frase }}
              </li>
            </ul>
          </section>
        </section>

        <p class="mt-4 text-xs text-mist-500">
          Dados lidos do banco (tabela estatistica_lote) · calculados pelo Python em
          {{ dataHora(dashboard.geradoEm) }} · linhas recebidas: {{ d.qualidade?.linhasRecebidas ?? '—' }},
          válidas: {{ d.qualidade?.linhasValidas ?? '—' }}
        </p>
      </template>

      <div class="mt-8">
        <TabelaClientes :clientes="clientes" :carregando="carregando" @alterado="recarregarClientes" />
      </div>

      <p class="mt-8 text-center text-sm text-mist-500">
        Precisa atualizar a base?
        <RouterLink to="/upload" class="text-flow-300 underline">Envie uma nova planilha</RouterLink>.
      </p>
    </main>
  </div>
</template>
