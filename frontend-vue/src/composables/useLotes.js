import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { buscarLote, listarLotes } from '../services/api'

export function useLotes(buscarCarteira, dadosSimulados) {
  const route = useRoute()
  const loteId = computed(() => String(route.query.lote ?? ''))
  const lotes = ref([])
  const lote = ref(null)
  const resultado = ref(null)
  const carregando = ref(false)
  const erro = ref('')
  const simulado = ref(false)
  let ultimaCarga = 0

  async function carregar() {
    const carga = ++ultimaCarga
    const id = loteId.value
    carregando.value = true
    erro.value = ''
    simulado.value = false
    lote.value = null
    resultado.value = null

    const [lista, dados] = await Promise.allSettled([
      listarLotes(),
      id ? buscarLote(id) : buscarCarteira(),
    ])
    if (carga !== ultimaCarga) return

    if (lista.status === 'fulfilled') lotes.value = lista.value
    if (dados.status === 'fulfilled') {
      if (id) {
        lote.value = dados.value.lote
        resultado.value = dados.value.resultado
        if (!lotes.value.some(({ id }) => id === lote.value.id)) {
          lotes.value = [lote.value, ...lotes.value]
        }
      } else {
        resultado.value = dados.value
      }
      if (lista.status === 'rejected') erro.value = lista.reason.message
    } else if (!id && dados.reason.status === 0) {
      resultado.value = dadosSimulados
      simulado.value = true
    } else {
      erro.value = dados.reason.message
    }
    carregando.value = false
  }

  watch(loteId, carregar, { immediate: true })

  return { loteId, lotes, lote, resultado, carregando, erro, simulado, carregar }
}
