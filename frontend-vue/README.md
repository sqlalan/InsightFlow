# InsightFlow CTI · Front-end

Interface para cadastro, login, importação de planilhas e consulta da carteira. Abra a [aplicação na Vercel](https://insightflow-cti.vercel.app/) ou a [demonstração com dados fictícios](https://insightflow-cti.vercel.app/demo).

## 1. Stack

| Tecnologia | Uso |
| --- | --- |
| Vue 3.5 · Composition API | Telas e componentes com `<script setup>`, referências reativas e valores computados. |
| Vite 8 · Vue Router 4 | Desenvolvimento, build, navegação e guardas de rota. |
| Pinia 4 | Estado compartilhado da sessão e da prévia da planilha. |
| Axios 1 | HTTP, token Bearer e tratamento de erros. |
| Tailwind CSS 4 · Chart.js 4 | Estilos responsivos e gráficos. |
| SheetJS (`xlsx`) | Leitura local de `.xlsx`, `.xls` e `.csv`. |

As versões resolvidas estão no [lockfile](package-lock.json).

## 2. Telas e validação

| Rota | Função |
| --- | --- |
| `/` e `/demo` | Apresentação pública e demonstração. |
| `/login` e `/cadastro` | Entrar ou solicitar conta de consultor, sujeita a aprovação. |
| `/upload` | Ler a primeira aba de arquivos de até 10 MB, mostrar a prévia e enviar linhas aptas. |
| `/dashboard` | Selecionar lote, ver indicadores, gráficos e insights e consultar a carteira. |
| `/relatorios` | Consultar o histórico e exportar a carteira em CSV. |
| `/usuarios` | Aprovar, bloquear ou reativar contas com perfil `ADMIN`. |

A prévia separa erros e avisos e informa a linha da planilha. Ao confirmar, `uploadStore.js` converte as linhas aptas em DTOs JSON, passa por `POST /api/clientes/validar` e envia o lote para `POST /api/uploads/validadas`. A validação no Vue facilita a correção. O servidor aplica as próprias regras nas duas chamadas e protege o fluxo mesmo quando a requisição chega fora da interface.

A SPA só acessa a API Java por HTTP. O Axios anexa o Bearer à requisição quando existe sessão e redireciona para o login após `401` fora da rota de login. O Router controla a navegação e o Java verifica as permissões no servidor.

## 3. Arquitetura e mapa de arquivos

```mermaid
flowchart LR
    V["View e componentes"] -->|"Login e upload"| S["Store · Pinia"]
    S --> A["Service · services/api.js"]
    V -->|"Consultas e gestão"| A
    A -->|"HTTP · Axios"| J["API Spring Boot"]
    A -->|"Sessão"| B["services/session.js"]
```

Views coordenam as telas. Componentes reutilizáveis cuidam da apresentação. Pinia concentra o estado de sessão e planilha. As consultas de dashboard e relatórios guardam estado nas telas e reutilizam o mesmo serviço HTTP.

```text
src/
├── App.vue, main.js, style.css
├── components/
│   ├── BrandLogo.vue
│   └── dashboard/, home/, layout/, upload/
├── router/
│   └── index.js
├── services/
│   └── api.js, session.js, dadosSimulados.js
├── stores/
│   └── authStore.js, uploadStore.js
└── views/
    ├── HomeView.vue, DemoView.vue
    ├── LoginView.vue, CadastroView.vue, UsuariosView.vue
    └── UploadView.vue, DashboardView.vue, RelatoriosView.vue
```

| Domínio | Onde alterar |
| --- | --- |
| Sessão e permissões da interface | [authStore.js](src/stores/authStore.js), [session.js](src/services/session.js), [router/index.js](src/router/index.js). A opção de lembrar a sessão seleciona `localStorage` ou `sessionStorage`. |
| Planilha | [UploadView.vue](src/views/UploadView.vue), [uploadStore.js](src/stores/uploadStore.js), [UploadPlanilha.vue](src/components/upload/UploadPlanilha.vue) e [ModalEnvio.vue](src/components/upload/ModalEnvio.vue). |
| Indicadores e relatórios | [DashboardView.vue](src/views/DashboardView.vue), [BaseChart.vue](src/components/dashboard/BaseChart.vue), [TabelaClientes.vue](src/components/dashboard/TabelaClientes.vue) e [RelatoriosView.vue](src/views/RelatoriosView.vue). |
| Gestão de contas | [CadastroView.vue](src/views/CadastroView.vue) e [UsuariosView.vue](src/views/UsuariosView.vue). |
| API | [api.js](src/services/api.js) centraliza rotas, Bearer e mensagens de erro. |

## 4. Executar e verificar

Na pasta `frontend-vue`, com Node.js 22.12+ ou 20.19+ na linha 20:

```powershell
Copy-Item .env.example .env.development
npm.cmd ci
npm.cmd run dev
```

Abra [localhost:5173](http://localhost:5173). `VITE_API_URL=http://localhost:8080` aponta para o Java local. Informe só a origem, pois as rotas em `api.js` já incluem `/api`. Reinicie o Vite após mudanças no ambiente. No Java, permita a origem do navegador em `CORS_ORIGINS`. Em macOS/Linux, use `cp` e `npm`.

```powershell
$env:VITE_API_URL = 'http://localhost:8080'
npm.cmd run build
npm.cmd run preview
```

O build sai em `dist/` e o preview abre em [localhost:4173](http://localhost:4173). Sem um valor definido no build, a distribuição usa a API Java do Render. Na Vercel, [vercel.json](vercel.json) encaminha as rotas para a SPA.

Siga a [ordem de inicialização](../README.md#4-execução-local), faça login e importe a [planilha de exemplo](../analytics-python/exemplos/CTI_Insights_modelo_upload_aula.xlsx). Confira na aba Rede do navegador as duas chamadas de validação e envio. Selecione o novo lote no dashboard.
