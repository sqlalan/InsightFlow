# Persistência PostgreSQL

O Spring Boot grava a carteira, as contas, a telemetria e os resultados por lote. O Python calcula os resultados e devolve os dados ao Java.

| Migração | Estrutura |
| --- | --- |
| [V1](../backend-java/src/main/resources/db/migration/V1__carteira_e_usuarios.sql) | Consultores, clientes, serviços, contratos, insights, telemetria e usuários. |
| [V2](../backend-java/src/main/resources/db/migration/V2__historico_de_importacoes.sql) | `lote_importacao`, que guarda metadados do envio e uma cópia do resultado para consulta histórica. |

## Configuração e execução

No perfil padrão, indique a conexão em `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`. O Spring executa o Flyway na inicialização e o Hibernate valida o modelo. No Neon, use o pooler para a API e a conexão direta em `DB_MIGRATION_URL` para o Flyway. Há variáveis opcionais de usuário e senha para a conexão de migração. [Configuração completa do Spring](../backend-java/README.md#variáveis-de-ambiente).

Se precisar aplicar os scripts manualmente **em um banco de estudo descartável**, use o cliente `psql`. A partir da raiz do repositório:

```powershell
psql -h localhost -U postgres -d ctiinsights -f database/schema.sql
```

O arquivo inclui as duas migrações com `\ir`. No fluxo normal da aplicação, deixe o Flyway gerenciar a execução e o histórico de versões.

## Verificação

Com a aplicação iniciada no perfil padrão e o banco de estudo configurado, execute:

```sql
SELECT version, description, success
FROM flyway_schema_history
WHERE version IS NOT NULL
ORDER BY installed_rank;

SELECT id, arquivo, processado_em
FROM lote_importacao
ORDER BY id DESC
LIMIT 5;
```

Espere encontrar as migrações V1 e V2 aplicadas e, após um upload bem-sucedido, uma linha para o novo lote. A suíte do Java verifica o histórico por lote em H2. A consulta acima e as migrações no PostgreSQL/Neon constam como verificações esperadas nesta revisão.
