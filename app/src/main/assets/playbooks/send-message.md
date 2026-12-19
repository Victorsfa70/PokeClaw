---
id: send_message
name: Enviar mensagem
triggers:
  - "send"
  - "send to"
  - "send a message"
  - "reply to"
  - "message"
  - "message"
  - "enviar"
  - "envie"
  - "envia"
  - "mande"
  - "mandem"
  - "mandar"
  - "diga"
  - "responder"
  - "responda"
  - "avise"
---

Quando o usuário quiser enviar uma mensagem para outra pessoa:

1. **send_message** → chame `send_message(contact="[nome da pessoa]", message="[mensagem]", app="[nome do aplicativo, WhatsApp por padrão]")`.
2. **finish** → chame `finish(summary="Mensagem '[mensagem]' enviada para [contato] pelo [aplicativo]")`.

Extraia do pedido do usuário:
- contact = nome da pessoa (por exemplo: "Mãe", "Namorada", "John").
- message = o que deve ser enviado (por exemplo: "oi", "Vou me atrasar", "今晚返屋企食飯").
- app = aplicativo desejado (use "WhatsApp" por padrão se não for especificado. Use "LINE", "Telegram" ou "Messages" se forem mencionados).

Use este playbook somente quando o usuário claramente quiser enviar uma mensagem para outra pessoa.
- Exemplo válido: `mande oi para minha mãe`, `diga à Alice que vou me atrasar`, `mande mensagem para John pelo Telegram`.
- Não use neste tipo de pedido: `diga oi`, `oi`, `me conte mais`, `diga de novo`, `o que você acha?`.
