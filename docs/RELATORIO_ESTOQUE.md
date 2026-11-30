# Relatório: estoque e preparação para o PDV local

## O que foi entregue

O ERP agora tem uma API de estoque que registra entradas e saídas, consulta saldo e apresenta o histórico por produto e loja. Também recebe os itens de uma venda feita no PDV e registra seu cancelamento integral.

O fluxo previsto é: **PDV salva a venda localmente → envia quando tiver conexão → ERP registra todos os itens e baixa o estoque → responde confirmando → PDV marca a venda como sincronizada**.

O aplicativo local e sua fila de sincronização ainda não foram construídos. A entrega implementa o lado do ERP desse fluxo, especificamente o efeito das vendas no estoque.

## Decisões adotadas

- **Saldo por produto:** o produto já pertence a uma loja. Existe no máximo um saldo por produto; não foi duplicado o vínculo com a loja.
- **Saldo inicial zero:** produtos sem movimentação retornam zero. O registro de saldo é criado na primeira movimentação, inclusive para produtos já cadastrados.
- **Saldo negativo permitido:** tanto entradas/saídas manuais quanto vendas podem resultar em saldo negativo. A consulta retorna `divergente: true`. Assim, uma venda já realizada offline não é recusada por falta de saldo no ERP. Isso não evita que vários caixas vendam a mesma última unidade: a divergência exige conferência posterior.
- **Histórico preservado:** ajustes são novas entradas ou saídas com motivo obrigatório. Não existe endpoint para editar ou apagar movimentações. Cancelar uma venda gera entradas inversas; não apaga suas saídas.
- **Data original e recebimento:** cada movimentação guarda `ocorridoEm` e `criadoEm`, usando instantes com fuso UTC. Os saldos anterior/posterior representam a ordem de processamento no ERP, não uma reconstrução retroativa do estoque físico.
- **Reenvios seguros:** a movimentação manual usa um UUID por produto; a venda usa um UUID por loja, persistido pelo PDV antes do primeiro envio. O mesmo identificador e os mesmos dados retornam o registro existente. Dados diferentes com a mesma identificação retornam conflito HTTP 409.
- **Vendas com vários itens:** cada produto deve aparecer uma única vez, com a quantidade agrupada. A API aceita até 500 produtos por venda. Cada saída tem uma identificação derivada da venda e do produto.
- **Atomicidade:** venda, movimentações e saldo são gravados na mesma transação. Se um item falhar, nenhum item daquela venda é confirmado.
- **Concorrência:** as escritas são serializadas por loja com bloqueio no PostgreSQL. Isso também protege o primeiro saldo e reenvios simultâneos. A versão do saldo foi mantida. É uma escolha simples para esta etapa; limita a quantidade de escritas simultâneas dentro da mesma loja.
- **Segurança:** os endpoints seguem a role `ADMIN_CLIENTE` e exigem vínculo ativo com o cliente da loja. Um produto de outra loja não pode ser movimentado pela URL da loja atual.
- **Produtos inativos:** continuam aceitando movimentações, permitindo registrar operações realizadas antes da inativação. Loja, cliente, revenda e acesso do usuário precisam estar ativos; caso contrário, a fila do futuro PDV deve manter a operação pendente para regularização.
- **Precisão:** quantidades usam até três casas decimais; datas são normalizadas para microssegundos para que a persistência não provoque falsos conflitos no reenvio.

## Endpoints

Todos exigem autenticação e autorização.

| Método | Rota | Função |
|---|---|---|
| GET | `/lojas/{lojaId}/estoques/{produtoId}` | Saldo e indicador de divergência |
| GET | `/lojas/{lojaId}/estoques/{produtoId}/movimentacoes?page=0&size=20` | Histórico, mais recente primeiro; máximo 100 por página |
| POST | `/lojas/{lojaId}/estoques/{produtoId}/movimentacoes` | Entrada ou saída manual |
| POST | `/lojas/{lojaId}/estoques/vendas` | Recebimento dos itens de uma venda |
| POST | `/lojas/{lojaId}/estoques/vendas/{vendaId}/cancelamento` | Cancelamento integral com reposição do estoque |

Os POSTs retornam HTTP 200 tanto no primeiro processamento quanto na repetição confirmada. O cliente deve verificar a resposta e só então marcar a operação como sincronizada.

### Entrada manual de 10 unidades

```json
{
  "operacaoId": "7de4452e-f312-4e8c-b27c-1b459cbb6ce4",
  "tipo": "ENTRADA",
  "quantidade": 10,
  "ocorridoEm": "2026-10-07T12:00:00Z",
  "motivo": "Saldo inicial conferido"
}
```

Para uma saída de 2, envie outro UUID, `tipo: "SAIDA"` e `quantidade: 2`. O saldo passa a 8. Quantidades são sempre positivas; o tipo define se soma ou subtrai. Para corrigir uma contagem, envie a diferença como entrada ou saída e explique no motivo.

### Venda enviada pelo PDV

Substitua o produto pelo identificador real da loja. O UUID pertence à venda e deve ser reutilizado em todas as tentativas de envio.

```json
{
  "vendaId": "71d70375-2286-4f78-9c7b-93ed3d8656e8",
  "ocorridoEm": "2026-10-07T12:10:00Z",
  "itens": [
    { "produtoId": 1, "quantidade": 2 }
  ]
}
```

Se a resposta se perder após o ERP gravar a venda, o PDV envia esse mesmo conteúdo novamente. O ERP confirma o registro existente sem baixar mais 2 unidades.

### Cancelamento

```json
{
  "ocorridoEm": "2026-10-07T12:15:00Z",
  "motivo": "Venda cancelada pelo operador"
}
```

Envie primeiro a venda e depois o cancelamento. Se o cancelamento chegar antes da venda, o ERP retorna 409 e ele deve continuar pendente. Reenvios idênticos do cancelamento não repetem a entrada. Reenviar uma venda já cancelada retorna seu estado cancelado, sem vendê-la novamente. O cancelamento implementado é integral e pressupõe reposição física dos produtos.

## Arquivos e organização

- `estoque/entity`: saldo, movimentação, origem e registro dos itens de venda.
- `estoque/dto`: contratos das requisições e respostas.
- `estoque/repository`: consultas de saldo, histórico e identificação de vendas recebidas.
- `estoque/service/EstoqueService.java`: acesso, movimentação, saldo e bloqueio por loja.
- `estoque/service/VendaEstoqueService.java`: recebimento, deduplicação e cancelamento integral.
- `estoque/controller`: endpoints de estoque e recebimento de vendas.
- `shared/config/ExceptionsHandler.java`: respostas para conflitos de concorrência e erros explícitos dos fluxos.
- `db/migration/V6__create_estoque.sql`: tabelas, sequences, índices e restrições. As migrations anteriores foram preservadas.
- `src/test/java/farcic/dev/erp_gestao/estoque/EstoqueIntegracaoTests.java`: testes com PostgreSQL real.

## Limites desta entrega e sequência do projeto

O registro `VendaEstoque` é o recebimento do efeito de uma venda no estoque. Ainda não é um módulo comercial completo: não contém preços, descontos, pagamentos, caixa ou documentos fiscais. Também não representa emissão fiscal em contingência.

O frontend de estoque foi acrescentado na expansão descrita abaixo. O programa do PDV, o banco local, o catálogo offline e a fila de sincronização continuam como próximas etapas, em projeto separado. O usuário registrado na movimentação é quem autenticou o envio; a identificação do caixa e do operador original offline deve fazer parte do desenho do PDV.

A tela de estoque já usa esses endpoints. Na futura implementação do PDV separado, construir a persistência local e a fila: guardar a operação e seu UUID antes de enviar, manter pendências em falhas e confirmar somente após resposta de sucesso. Não gerar um novo UUID a cada tentativa.

## Validação

Validação concluída com PostgreSQL real e perfil `test`:

- A suíte completa passou com 111 testes na primeira execução com acesso ao banco.
- Após acrescentar três verificações finais, os 10 testes de estoque passaram novamente. Junto aos 104 testes existentes, são **114 testes aprovados**, sem falhas ou erros.
- Cobertura nova: saldo inicial, entrada/saída e histórico; reenvio manual; conflito de conteúdo; venda offline e saldo negativo; cancelamento e reenvio após cancelamento; rollback de todos os itens; reenvios concorrentes; entradas concorrentes; autenticação e vínculo; produto de outra loja; precisão das datas; endpoints HTTP de recebimento e cancelamento.
- A migration V6 foi aplicada no banco de testes e validada pela inicialização do Hibernate. Nenhuma migration foi executada por esta tarefa no banco principal.
- `git diff --check` passou.

Comandos utilizados: `./mvnw -q test` e, após ampliar a cobertura, `./mvnw -q -Dtest=EstoqueIntegracaoTests test`. O PostgreSQL exclusivo de testes foi iniciado com `docker compose --profile test up -d --wait postgres-test`. As primeiras tentativas falharam por restrições de rede do sandbox; as execuções autorizadas concluíram com sucesso.

Os testes verificam o lado do ERP. Não houve teste de um PDV real ou do frontend de estoque, que ainda não existem.

## Expansão da gestão web

A interface agora consulta saldos, registra movimentações manuais, exibe o histórico e recupera envios pendentes do navegador. A área de estoque inclui preços e mínimos, enquanto o dashboard apresenta indicadores reais. Produtos inativos continuam disponíveis na consulta de estoque.

Endpoints acrescentados:

- `GET /lojas/{lojaId}/gestao/produtos`: lista paginada com busca, situação e filtro de saldo; inclui produtos sem saldo registrado.
- `GET /lojas/{lojaId}/gestao/produtos/{produtoId}`: dados de gestão do produto, inclusive inativo.
- `PUT /lojas/{lojaId}/gestao/produtos/{produtoId}/parametros`: preço de venda, estoque mínimo e versão esperada. Versão inicial zero; conflito de edição retorna 409.
- `GET /lojas/{lojaId}/gestao/resumo`: indicadores acumulados da loja.
- `GET /lojas/{lojaId}/estoques/vendas`: vendas recebidas, paginadas, com filtro opcional `cancelada`.
- `GET /lojas/{lojaId}/estoques/vendas/{vendaId}`: consulta de uma venda recebida.

A paginação nova limita cada página a 100 registros. Todos esses endpoints exigem `ADMIN_CLIENTE` e vínculo ativo. O contrato está em [openapi-gestao.json](openapi-gestao.json).

A migration V7 acrescenta parâmetros comerciais do produto; não modifica o histórico de estoque ou os conteúdos das vendas recebidas. O preço atual não é usado para atribuir valores às vendas antigas. Os testes e números da seção de validação anterior descrevem a entrega original, não a expansão posterior.
