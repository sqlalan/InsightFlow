<script setup>
import { useRoute, useRouter } from 'vue-router'

defineProps({
  lotes: { type: Array, required: true },
  selecionado: { type: String, required: true },
  carregando: Boolean,
})

const route = useRoute()
const router = useRouter()
const formatoData = new Intl.DateTimeFormat('pt-BR', { dateStyle: 'short', timeStyle: 'short' })

function selecionar(id) {
  router.push({ path: route.path, query: { ...route.query, lote: id || undefined } })
}
</script>

<template>
  <label class="block min-w-0">
    <span class="block text-xs font-medium text-mist-300">Origem dos dados</span>
    <select
      class="mt-2 max-w-full rounded-lg border border-white/10 bg-ink-900 px-3 py-2 text-sm text-mist-200 disabled:opacity-60"
      :value="selecionado"
      :disabled="carregando"
      @change="selecionar($event.target.value)"
    >
      <option value="">Carteira consolidada</option>
      <option v-if="selecionado && !lotes.some(({ id }) => String(id) === selecionado)" :value="selecionado">
        Lote #{{ selecionado }}
      </option>
      <option v-for="lote in lotes" :key="lote.id" :value="String(lote.id)">
        #{{ lote.id }} · {{ lote.arquivo }} · {{ formatoData.format(new Date(lote.processadoEm)) }}
      </option>
    </select>
  </label>
</template>
