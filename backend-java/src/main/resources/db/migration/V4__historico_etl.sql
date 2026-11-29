-- Os lotes antigos guardam um retrato da planilha, independentemente da carteira atual.
DO $$
DECLARE
    anterior RECORD;
    novo_id BIGINT;
    dados JSONB;
BEGIN
    FOR anterior IN SELECT * FROM lote_importacao ORDER BY id LOOP
        dados := anterior.resultado::JSONB;

        INSERT INTO upload_lote (arquivo_nome, enviado_em, status, total_linhas,
                                 linhas_validas, linhas_invalidas, mensagem)
        VALUES (anterior.arquivo, anterior.processado_em AT TIME ZONE 'UTC', 'PROCESSADO',
                anterior.linhas_recebidas, anterior.linhas_processadas,
                anterior.linhas_recebidas - anterior.linhas_processadas, 'Lote do histórico anterior.')
        RETURNING id INTO novo_id;

        INSERT INTO estatistica_lote (lote_id, gerado_em, resultado)
        WITH clientes AS (
            SELECT item AS registro, (item->>'faturamentoAnual')::NUMERIC AS faturamento
            FROM jsonb_array_elements(dados->'clientes') AS item
        )
        SELECT novo_id, anterior.processado_em AT TIME ZONE 'UTC', jsonb_build_object(
            'resumo', jsonb_build_object(
                'totalClientes', anterior.linhas_processadas,
                'totalContratos', dados #> '{indicadores,totalContratos}',
                'faturamentoTotal', dados #> '{indicadores,faturamentoTotal}',
                'media', dados #> '{indicadores,faturamentoMedio}',
                'mediana', (SELECT percentile_cont(0.5) WITHIN GROUP (ORDER BY faturamento) FROM clientes),
                'desvioPadrao', (SELECT stddev_samp(faturamento) FROM clientes)
            ),
            'porSegmento', (SELECT jsonb_agg(jsonb_build_object('segmento', item->'rotulo', 'clientes', item->'valor'))
                            FROM jsonb_array_elements(dados #> '{indicadores,clientesPorSegmento}') AS item),
            'porNivel', (SELECT jsonb_agg(jsonb_build_object('nivel', item->'rotulo', 'clientes', item->'valor'))
                         FROM jsonb_array_elements(dados #> '{indicadores,clientesPorNivel}') AS item),
            'porConsultor', (SELECT jsonb_agg(jsonb_build_object('consultor', consultor, 'clientes', quantidade))
                             FROM (SELECT registro->>'consultor' AS consultor, count(*) AS quantidade
                                   FROM clientes WHERE registro->>'consultor' IS NOT NULL GROUP BY 1) AS grupos),
            'porServico', (SELECT jsonb_agg(jsonb_build_object('servico', item->'rotulo', 'contratos', item->'valor'))
                           FROM jsonb_array_elements(dados #> '{indicadores,contratosPorServico}') AS item),
            'porMes', (SELECT jsonb_agg(jsonb_build_object('mes', item->'rotulo', 'clientes', item->'valor'))
                       FROM jsonb_array_elements(dados #> '{indicadores,evolucaoContratacoes}') AS item),
            'topClientes', (SELECT jsonb_agg(jsonb_build_object(
                                'codigo', registro->'codigoCti', 'segmento', registro->'segmento',
                                'nivel', registro->'nivel', 'faturamento', faturamento) ORDER BY faturamento DESC)
                            FROM (SELECT * FROM clientes WHERE faturamento IS NOT NULL
                                  ORDER BY faturamento DESC LIMIT 5) AS maiores),
            'qualidade', jsonb_build_object(
                'linhasRecebidas', anterior.linhas_recebidas,
                'linhasValidas', anterior.linhas_processadas,
                'linhasInvalidas', anterior.linhas_recebidas - anterior.linhas_processadas,
                'duplicadosRemovidos', dados #> '{qualidade,codigosDuplicados}',
                'faturamentoAusente', dados #> '{qualidade,faturamentoAusente}'
            ),
            'insights', (SELECT jsonb_agg(item->'resumo')
                         FROM jsonb_array_elements(dados->'insights') AS item)
        )::TEXT;
    END LOOP;
END $$;
