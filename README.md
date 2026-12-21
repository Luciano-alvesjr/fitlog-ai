# FitLog AI

Assistente de registro alimentar e de treino por voz no WhatsApp.

**Primeira etapa em develop** — verificação HTTP da URL do webhook da Meta. A recepção de mensagens, a transcrição e o armazenamento ainda estão no planejamento.

## Testes locais

Com Java 21 e Maven 3.9, execute `mvn test`. Os testes usam MockMvc e um token fictício, sem conta da Meta ou acesso ao WhatsApp.

Para executar o servidor, defina a variável de ambiente `WHATSAPP_VERIFY_TOKEN` fora do repositório e execute `mvn spring-boot:run`. A aplicação requer um token não vazio.

| GET /webhook | Resultado esperado |
| --- | --- |
| hub.mode=subscribe, hub.verify_token correto e hub.challenge=00123 | 200 com o texto 00123 |
| Modo ou token incorreto | 403 |
| Parâmetro obrigatório ausente | 400 |

O token de verificação é escolhido pelo operador. Mantenha-o separado do token de acesso da API e do segredo de assinatura do aplicativo.

## Próximas entregas

1. Receber POST assinado, verificar a assinatura sobre o corpo original e evitar duplicidade por ID de mensagem.
2. Baixar o áudio, transcrever em português e devolver o texto no mesmo chat.
3. Extrair várias ações por mensagem e permitir correções por voz e botões.
4. Persistir refeições, porções, pesagens e séries no PostgreSQL por usuário.
5. Gerar painéis de macros, médias semanais de peso e comparativos mensais.

A branch `develop` concentra as mudanças em avaliação. A integração em `main` ocorre após testes e revisão.
