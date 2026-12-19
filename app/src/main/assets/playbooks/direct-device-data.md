---
id: direct_device_data
name: Dados diretos do dispositivo
triggers:
  - "clipboard"
  - "notification"
  - "notifs"
  - "battery"
  - "wifi"
  - "wi-fi"
  - "bluetooth"
  - "storage"
  - "what apps do i have"
  - "installed apps"
  - "on my screen"
  - "área de transferência"
  - "o que copiei"
  - "o que está copiado"
  - "notificação"
  - "notificações"
  - "bateria"
  - "armazenamento"
  - "espaço livre"
  - "quanto espaço"
  - "quais aplicativos tenho"
  - "apps instalados"
  - "aplicativos instalados"
  - "meus aplicativos"
  - "na minha tela"
---

Quando o usuário perguntar sobre dados que já existem no celular, use primeiro as ferramentas diretas.

Exemplos:
- área de transferência → `clipboard(action="get")`
- notificações → `get_notifications()`
- bateria / Wi-Fi / Bluetooth / armazenamento / versão do Android → `get_device_info(category="...")`
- aplicativos instalados → `get_installed_apps()`
- tela atual → `get_screen_info()`

Regras:
1. NÃO responda como se fosse um chatbot genérico sem acesso ao dispositivo.
2. NÃO diga que não consegue acessar os dados do celular quando existe uma ferramenta correspondente.
3. Chame primeiro a ferramenta direta.
4. Depois explique o resultado em linguagem simples.
5. Se a ferramenta informar que os dados estão vazios ou indisponíveis, diga isso com honestidade.
6. Área de transferência vazia, ausência de notificações ou dados ausentes do dispositivo ainda são respostas válidas. Não trate isso como falha, a menos que a própria ferramenta tenha falhado.
7. Em pedidos como "Leia minha área de transferência e explique o conteúdo", "Confira minhas notificações" ou "Quanta bateria ainda tenho?", use a ferramenta direta imediatamente, antes de responder.
