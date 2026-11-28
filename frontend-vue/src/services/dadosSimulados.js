/**
 * Dados fictícios exibidos quando a API não responde.
 *
 * Na Sprint 2 o Front-end precisa ser navegável sozinho, só com `npm run dev`.
 * Dashboard e Relatórios tentam a API primeiro; se o servidor não estiver no ar,
 * usam estes valores e avisam na tela que são simulados. Os formatos seguem os
 * DTOs do Back-end (DashboardResponse, ClienteResponse, InsightResponse,
 * TelemetriaResponse), então a tela é a mesma nos dois casos.
 */

export const dashboardSimulado = {
  lote: {
    id: 2,
    arquivoNome: 'carteira_cti.xlsx',
    enviadoEm: '2026-09-30T14:20:00',
    status: 'PROCESSADO',
    totalLinhas: 52,
    linhasValidas: 48,
    linhasInvalidas: 4,
    mensagem: 'ETL concluído: 48 clientes e 112 contratos gravados.',
  },
  geradoEm: '2026-09-30T14:20:04',
  estatisticas: {
    resumo: {
      totalClientes: 48,
      totalContratos: 112,
      faturamentoTotal: 86_400_000,
      media: 1_800_000,
      mediana: 1_150_000,
      desvioPadrao: 1_620_000,
    },
    porSegmento: [
      { segmento: 'Indústria', clientes: 15 },
      { segmento: 'Comércio', clientes: 11 },
      { segmento: 'Serviços', clientes: 9 },
      { segmento: 'Saúde', clientes: 6 },
      { segmento: 'Educação', clientes: 4 },
      { segmento: 'Governo', clientes: 3 },
    ],
    porNivel: [
      { nivel: 'A', clientes: 9 },
      { nivel: 'B', clientes: 21 },
      { nivel: 'C', clientes: 18 },
    ],
    porConsultor: [
      { consultor: 'Ana Souza', faturamentoTotal: 31_200_000 },
      { consultor: 'Carlos Lima', faturamentoTotal: 24_800_000 },
      { consultor: 'Juliana Rocha', faturamentoTotal: 18_100_000 },
      { consultor: 'Pedro Alves', faturamentoTotal: 12_300_000 },
    ],
    porServico: [
      { servico: 'Link Dedicado', contratos: 38 },
      { servico: 'Cloud', contratos: 29 },
      { servico: 'Telefonia', contratos: 25 },
      { servico: 'Segurança', contratos: 20 },
    ],
    porMes: [
      { mes: '2025-01', clientes: 6 },
      { mes: '2025-02', clientes: 9 },
      { mes: '2025-03', clientes: 7 },
      { mes: '2025-04', clientes: 11 },
      { mes: '2025-05', clientes: 15 },
    ],
    topClientes: [
      { codigo: 'CTI027', nome: 'Indústria Prime', segmento: 'Indústria', nivel: 'A', faturamento: 9_800_000 },
      { codigo: 'CTI015', nome: 'Hospital Vida', segmento: 'Saúde', nivel: 'A', faturamento: 7_400_000 },
      { codigo: 'CTI035', nome: 'Fábrica Nacional', segmento: 'Indústria', nivel: 'A', faturamento: 6_900_000 },
    ],
    qualidade: { linhasRecebidas: 52, linhasValidas: 48 },
    insights: [
      'Indústria concentra 31,3% da carteira. Concentrar o esforço comercial aqui rende mais por contato.',
      'Faturamento médio de R$ 1.800.000,00 e mediano de R$ 1.150.000,00. Poucos clientes muito grandes puxam a média para cima.',
      'Link Dedicado aparece em 38 contratos. É o serviço principal da carteira e o candidato natural a um pacote combinado.',
    ],
  },
}

export const clientesSimulados = [
  { id: 1, codigoCti: 'CTI001', segmento: 'Indústria', nivel: 'A', faturamentoAnual: 12_500_000, faixaFaturamento: 'R$ 4,8 mi a R$ 30 mi', consultor: 'Ana Souza', contratosAtivos: 4 },
  { id: 2, codigoCti: 'CTI002', segmento: 'Comércio', nivel: 'B', faturamentoAnual: 1_250_000, faixaFaturamento: 'R$ 360 mil a R$ 4,8 mi', consultor: 'Bruno Lima', contratosAtivos: 2 },
  { id: 3, codigoCti: 'CTI003', segmento: 'Serviços', nivel: 'C', faturamentoAnual: 290_000, faixaFaturamento: 'Até R$ 360 mil', consultor: 'Carla Dias', contratosAtivos: 1 },
  { id: 4, codigoCti: 'CTI004', segmento: 'Saúde', nivel: 'B', faturamentoAnual: 3_100_000, faixaFaturamento: 'R$ 360 mil a R$ 4,8 mi', consultor: 'Ana Souza', contratosAtivos: 3 },
  { id: 5, codigoCti: 'CTI005', segmento: 'Indústria', nivel: 'A', faturamentoAnual: 34_000_000, faixaFaturamento: 'Acima de R$ 30 mi', consultor: 'Bruno Lima', contratosAtivos: 5 },
  { id: 6, codigoCti: 'CTI006', segmento: 'Educação', nivel: 'C', faturamentoAnual: 180_000, faixaFaturamento: 'Até R$ 360 mil', consultor: 'Carla Dias', contratosAtivos: 1 },
]

export const insightsSimulados = [
  { id: 1, tipo: 'Segmento', resumo: 'Indústria concentra 31% da carteira e a maior parte dos clientes nível A.', geradoEm: '2026-09-30T14:20:00' },
  { id: 2, tipo: 'Faturamento', resumo: 'Metade dos clientes está na faixa de R$ 360 mil a R$ 4,8 mi de faturamento anual.', geradoEm: '2026-09-30T14:20:00' },
  { id: 3, tipo: 'Serviço', resumo: 'Link Dedicado é o serviço mais contratado, presente em 38 contratos.', geradoEm: '2026-09-30T14:20:00' },
]

export const telemetriaSimulada = [
  { id: 2, evento: 'ETL_PYTHON', status: 'OK', detalhe: 'Lote 2: 52 clientes gravados', duracaoMs: 4200, timestamp: '2026-09-30T14:20:00' },
  { id: 1, evento: 'ETL_PYTHON', status: 'OK', detalhe: 'Lote 1: 48 clientes gravados', duracaoMs: 5100, timestamp: '2026-09-23T10:02:00' },
]

/** Resumo da qualidade da última planilha: o que o tratamento encontrou. */
export const qualidadeSimulada = {
  registros: 52,
  camposVazios: 7,
  duplicidades: 4,
  registrosValidos: 48,
}
