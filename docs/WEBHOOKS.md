# Webhooks do MetaLab

## Como cadastrar um destino

As rotas de administração exigem uma sessão válida de usuário com perfil `ADMIN` e o cabeçalho `X-Requested-With: metalab`.

- `GET /api/admin/webhooks`: lista destinos ativos e inativos, sem revelar segredos.
- `POST /api/admin/webhooks`: cadastra um destino.
- `PATCH /api/admin/webhooks/{id}/status`: ativa ou desativa um destino.

Exemplo de criação:

```json
{
  "nome": "CRM da campanha",
  "url": "https://integracao.exemplo.com/metalab",
  "eventos": ["participacao.criada", "sorteio.realizado"]
}
```

A resposta de criação contém o campo `segredo`. Ele é exibido uma única vez: copie-o e guarde-o no sistema que receberá os eventos. O banco guarda apenas a versão cifrada desse segredo.

Os destinos precisam usar HTTPS. O envio não segue redirecionamentos e recusa endereços locais, privados ou reservados após a resolução DNS.

## Eventos disponíveis

### `participacao.criada`

Enviado depois que uma inscrição é salva. O payload inclui identificador da participação, identificador e slug da campanha.

### `sorteio.realizado`

Enviado depois que o resultado e os ganhadores são persistidos. Inclui identificador do sorteio, campanha, prêmio, quantidade e identificadores/posições das participações ganhadoras.

Por minimização de dados, os payloads não incluem nome, CPF, e-mail ou telefone dos participantes.

## Cabeçalhos de entrega

Cada POST enviado pelo MetaLab contém:

- `Content-Type: application/json`
- `X-MetaLab-Event`: nome do evento.
- `X-MetaLab-Event-Id`: identificador único do evento.
- `X-MetaLab-Signature`: assinatura no formato `sha256=<hexadecimal>`.

A assinatura é HMAC-SHA256 do corpo JSON bruto, usando o segredo retornado na criação do destino. O receptor deve calcular o HMAC com os bytes exatos recebidos e comparar as assinaturas em tempo constante.

## Fila, tentativas e falhas

O evento é gravado em `webhook_logs` na mesma transação da inscrição ou do sorteio. Um worker separado consulta a fila e faz a entrega.

Respostas HTTP 2xx são marcadas como `ENVIADO`. Falhas de rede ou respostas não-2xx são repetidas com intervalos crescentes (1, 5, 15 e 60 minutos). Após cinco tentativas, o registro passa para `FALHA`. Os detalhes técnicos ficam na tabela `webhook_logs`.

## Chave de cifragem

A configuração usa `WEBHOOK_SECRET_KEY` para cifrar os segredos dos destinos. Enquanto essa variável não estiver definida, o projeto deriva a chave a partir de `CPF_CHAVE` para manter compatibilidade com a configuração já existente.

**Importante:** defina uma chave estável antes de cadastrar destinos em produção. Alterar a chave depois de cadastrar webhooks impede a decifragem dos segredos já salvos; nesse caso, os destinos precisarão ser cadastrados novamente.

## Rate Limit

- Login: cinco falhas por combinação de e-mail e IP em 15 minutos. Um login bem-sucedido limpa o contador.
- Inscrição pública: até 120 solicitações por IP em dez minutos; tentativas que falham no CAPTCHA também contam.

Os contadores são armazenados no PostgreSQL com a chave de identificação em SHA-256 e limpeza periódica de registros antigos.
