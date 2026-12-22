# FitLog AI

Assistente de registro alimentar e de treino por voz no WhatsApp.

**Piloto em develop** — verificação da URL e recepção de eventos assinados de texto e áudio.

## Testes locais

Com Java 21 e Maven 3.9, execute `mvn test`. Os testes usam MockMvc e um token fictício, sem conta da Meta ou acesso ao WhatsApp.

Para executar o servidor, defina a variável de ambiente `WHATSAPP_VERIFY_TOKEN` fora do repositório e execute `mvn spring-boot:run`. A aplicação requer um token não vazio.

| GET /webhook | Resultado esperado |
| --- | --- |
| hub.mode=subscribe, hub.verify_token correto e hub.challenge=00123 | 200 com o texto 00123 |
| Modo ou token incorreto | 403 |
| Parâmetro obrigatório ausente | 400 |

O token de verificação é escolhido pelo operador. Mantenha-o separado do token de acesso da API e do segredo de assinatura do aplicativo.

## POST /webhook

Configure WHATSAPP_APP_SECRET com o segredo do aplicativo Meta fora do repositório. Sem ele, POST devolve 503 e GET continua disponível. O servidor valida X-Hub-Signature-256 sobre os bytes originais antes de interpretar o JSON. Assinatura ausente ou inválida retorna 403. JSON inválido ou mensagem de texto ou áudio incompleta retorna 400.

O piloto guarda remetente, ID, tipo e texto ou ID de mídia das últimas 100 mensagens em memória, ignorando IDs repetidos nessa janela. Reiniciar o processo limpa a memória. Status de entrega e tipos sem suporte são ignorados. HTTP 200 confirma o recebimento, sem resposta automática no chat. Use apenas dados de teste.

## Próximas entregas

1. Restringir o piloto a remetentes autorizados e persistir eventos com ID único.
2. Baixar o áudio, transcrever em português e devolver o texto no mesmo chat.
3. Extrair várias ações por mensagem e permitir correções por voz e botões.
4. Persistir refeições, porções, pesagens e séries no PostgreSQL por usuário.
5. Gerar painéis de macros, médias semanais de peso e comparativos mensais.

A branch `develop` concentra as mudanças em avaliação. A integração em `main` ocorre após testes e revisão.
