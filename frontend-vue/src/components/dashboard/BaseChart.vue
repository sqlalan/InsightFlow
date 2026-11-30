<script setup>
// BaseChart.vue — desenha UM gráfico com Chart.js (aula de Dashboard).
// O dashboard usa este componente 5 vezes, trocando só o tipo, os nomes e os números.
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { Chart, registerables } from 'chart.js' // Chart.js: a biblioteca que desenha gráficos no <canvas>
import { CORES, escalasPadrao, opcoesBase } from './grafico' // grafico.js guarda as cores e o visual dos gráficos

Chart.register(...registerables) // liga todos os tipos de gráfico (barra, linha, rosca...)

const props = defineProps({
  tipo: { type: String, default: 'bar' }, // 'bar' | 'line' | 'doughnut'
  rotulos: { type: Array, default: () => [] }, // nomes (eixo): Comércio, Indústria...
  valores: { type: Array, default: () => [] }, // números (altura das barras)
  titulo: { type: String, default: '' }, // nome da série, aparece no tooltip
  horizontal: Boolean, // true = barras deitadas (bom para nomes grandes)
  moeda: Boolean, // true = números em R$
})

const canvas = ref(null) // aponta para o <canvas> do template
let grafico = null // o gráfico atual, guardado para poder apagar depois

const real = new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL', maximumFractionDigits: 0 })
const curto = new Intl.NumberFormat('pt-BR', { notation: 'compact', maximumFractionDigits: 1 })
const formatar = (n) => (props.moeda ? real.format(n) : n.toLocaleString('pt-BR'))

/** Monta a série conforme o tipo: rosca tem uma cor por fatia; linha tem área preenchida. */
function serie() {
  const base = { label: props.titulo, data: props.valores }
  if (props.tipo === 'doughnut') {
    return { ...base, backgroundColor: CORES, borderColor: '#080d19', borderWidth: 3, hoverOffset: 6 }
  }
  if (props.tipo === 'line') {
    return {
      ...base,
      borderColor: CORES[1],
      backgroundColor: 'rgba(79, 140, 255, 0.18)',
      pointBackgroundColor: CORES[1],
      pointRadius: 3,
      borderWidth: 2,
      tension: 0.35,
      fill: true,
    }
  }
  return { ...base, backgroundColor: CORES[0], borderRadius: 6, maxBarThickness: 42 }
}

/** Eixos do tema. Nas barras deitadas, os números vão para o eixo x e os nomes para o y. */
function escalas() {
  const { x: eixoNomes, y: eixoNumeros } = escalasPadrao({ rotacao: props.tipo === 'line' ? 45 : 0 })
  // "R$ 2,3 mi" no eixo em vez de "2.261.250".
  eixoNumeros.ticks.callback = (v) => (props.moeda ? `R$ ${curto.format(v)}` : v.toLocaleString('pt-BR'))
  return props.horizontal ? { x: eixoNumeros, y: eixoNomes } : { x: eixoNomes, y: eixoNumeros }
}

function desenhar() {
  grafico?.destroy() // apaga o desenho antigo, se houver
  const rosca = props.tipo === 'doughnut'
  grafico = new Chart(canvas.value, {
    type: props.tipo,
    data: { labels: props.rotulos, datasets: [serie()] },
    options: opcoesBase({
      raiz: { indexAxis: props.horizontal ? 'y' : 'x', ...(rosca ? { cutout: '62%' } : {}) },
      scales: rosca ? undefined : escalas(),
      plugins: {
        legend: {
          display: rosca, // legenda só na rosca
          position: 'bottom',
          labels: { color: '#b3c1d6', boxWidth: 10, boxHeight: 10, padding: 16, usePointStyle: true },
        },
        tooltip: {
          ...opcoesBase().plugins.tooltip,
          callbacks: { label: (item) => formatar(item.raw) },
        },
      },
    }),
  })
}

onMounted(desenhar) // desenha quando a tela abre
watch(() => [props.rotulos, props.valores], desenhar) // redesenha se os dados mudarem
onBeforeUnmount(() => grafico?.destroy()) // limpa ao sair da tela
</script>

<template>
  <canvas ref="canvas"></canvas>
</template>
