<script setup>
// StatusBadge.vue — etiqueta colorida com o status do lote (aula de Dashboard).
import { computed } from 'vue'

const props = defineProps({ status: { type: String, default: '' } })

// O status chega do banco em maiúsculas; a etiqueta mostra o nome e a cor.
const ESTILOS = {
  PROCESSADO: { texto: 'Processado', classe: 'bg-trust-500/15 text-trust-400' },
  PROCESSANDO: { texto: 'Processando', classe: 'bg-amber-500/15 text-amber-300' },
  ERRO: { texto: 'Erro', classe: 'bg-red-500/15 text-red-300' },
}

const estilo = computed(
  () => ESTILOS[props.status] ?? { texto: props.status, classe: 'bg-white/10 text-mist-300' },
)
</script>

<template>
  <span class="inline-block rounded-full px-2.5 py-0.5 text-xs font-semibold" :class="estilo.classe">
    {{ estilo.texto }}
  </span>
</template>
