# Frontend Vue

O Vue 3 apresenta o portal, a revisão de planilhas e o painel comercial. O Vue Router protege as telas internas, o Pinia mantém o estado da sessão e do upload, o SheetJS lê as planilhas e o Chart.js desenha os gráficos. O cliente Axios em [`src/services/api.js`](src/services/api.js) envia o token Bearer ao Spring Boot e traduz os erros da API.

## Configuração e execução

Use Node.js 22.12 ou superior da linha 22, ou uma versão mais recente compatível com o Vite. A partir desta pasta, em PowerShell:

```powershell
npm.cmd ci
Copy-Item .env.example .env.development
npm.cmd run dev
```

`VITE_API_URL` aponta para a origem do Spring Boot, sem `/api` no final. O padrão é `http://localhost:8080`. Abra [o Vue local](http://localhost:5173) e entre com uma conta ativa da API. No perfil local, use a porta 5173 para desenvolvimento ou 4173 para preview. Para liberar outra origem nesse perfil, sobrescreva a propriedade `cors.allowed-origins` no Spring. Na Vercel, configure a variável antes do build. [Configuração da Vercel](vercel.json).

## Telas e fluxo de dados

| Rota | Comportamento |
| --- | --- |
| `/`, `/login`, `/cadastro` | Apresentação, login na API e solicitação de conta. |
| `/upload` | Lê XLSX, XLS ou CSV, exibe a prévia e permite revisar as linhas. Valida as selecionadas em `POST /api/clientes/validar` e gera um XLSX para enviar ao Spring. |
| `/dashboard` | Consulta a carteira atual ou um lote histórico. A edição fica na carteira atual. |
| `/relatorios` | Mostra qualidade, histórico ou contratos do lote e exporta CSV. |
| `/usuarios` | Administradores aprovam ou bloqueiam contas. |

Dashboard e Relatórios usam o parâmetro `?lote=<id>` para compartilhar a seleção. A carteira atual pode exibir dados simulados sinalizados quando as consultas falham. A navegação interna exige sessão.

## Build e roteiro manual

```powershell
npm.cmd run build
npm.cmd run preview
```

O `package.json` oferece build e preview, sem script de testes automatizados. Em ambientes Windows que retornarem `spawn EPERM` ao carregar a configuração, o comando `npm.cmd run build -- --configLoader native` concluiu a compilação desta revisão.

Com a API ligada, entre com o administrador local, envie [a planilha fictícia](../analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx), confira o novo lote no dashboard e exporte o CSV em Relatórios. Confira também a recusa de formato inválido e o redirecionamento para o login ao abrir o painel sem sessão. Esses resultados são esperados no navegador. [Resultados observados](../docs/RELATORIO_RECHE.md).
