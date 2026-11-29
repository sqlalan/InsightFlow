<script setup>
import { RouterLink } from 'vue-router'
import BrandLogo from '../components/BrandLogo.vue'
import BaseChart from '../components/dashboard/BaseChart.vue'
import CardIndicador from '../components/dashboard/CardIndicador.vue'
import PainelGrafico from '../components/dashboard/PainelGrafico.vue'
import { dashboardSimulado } from '../services/dadosSimulados'

const { resumo, porSegmento, porServico, insights } = dashboardSimulado.estatisticas
</script>

<template>
  <div class="min-h-screen bg-ink-950">
    <header class="border-b border-white/10">
      <div class="mx-auto flex max-w-6xl flex-wrap items-center justify-between gap-4 px-5 py-5 sm:px-8">
        <RouterLink to="/" aria-label="Página inicial">
          <BrandLogo />
        </RouterLink>
        <RouterLink to="/login" class="text-sm font-medium text-flow-300 hover:text-flow-200">
          Entrar com minha conta
        </RouterLink>
      </div>
    </header>

    <main class="mx-auto max-w-6xl space-y-6 px-5 py-10 sm:px-8">
      <div>
        <h1 class="text-2xl font-semibold text-white sm:text-3xl">Demonstração do painel</h1>
        <p class="mt-2 text-sm text-mist-400">
          Explore uma carteira fictícia e veja como o InsightFlow CTI apresenta os resultados.
        </p>
      </div>

      <section aria-label="Indicadores" class="grid gap-4 sm:grid-cols-3">
        <CardIndicador rotulo="Clientes" :valor="resumo.totalClientes" />
        <CardIndicador rotulo="Contratos" :valor="resumo.totalContratos" />
        <CardIndicador rotulo="Faturamento total" formato="moeda" :valor="resumo.faturamentoTotal" />
      </section>

      <div class="grid gap-4 lg:grid-cols-2">
        <PainelGrafico titulo="Clientes por segmento">
          <BaseChart
            tipo="doughnut"
            titulo="Clientes"
            :rotulos="porSegmento.map((item) => item.segmento)"
            :valores="porSegmento.map((item) => item.clientes)"
          />
        </PainelGrafico>
        <PainelGrafico titulo="Serviços mais contratados">
          <BaseChart
            horizontal
            titulo="Contratos"
            :rotulos="porServico.map((item) => item.servico)"
            :valores="porServico.map((item) => item.contratos)"
          />
        </PainelGrafico>
      </div>

      <section class="rounded-2xl border border-white/10 bg-ink-900/60 p-5 sm:p-6">
        <h2 class="text-base font-semibold text-white">Insights da carteira fictícia</h2>
        <ul class="mt-4 space-y-3 text-sm text-mist-300">
          <li v-for="insight in insights" :key="insight" class="rounded-lg bg-white/5 px-4 py-3">
            {{ insight }}
          </li>
        </ul>
      </section>
    </main>
  </div>
</template>
