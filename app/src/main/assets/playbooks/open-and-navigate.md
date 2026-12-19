---
id: open_and_navigate
name: Abrir aplicativo e executar uma ação
triggers:
  - "open"
  - "go to"
  - "check"
  - "navigate"
  - "abrir"
  - "abra"
  - "ir para"
  - "verificar"
  - "conferir"
  - "navegar"
---

Quando o usuário quiser abrir um aplicativo e fazer algo dentro dele:

1. **open_app** → chame `open_app(package_name="[app]")` para abrir o aplicativo PRIMEIRO.
2. **get_screen_info** → veja o que aparece na tela.
3. Faça o que o usuário pediu (tocar, rolar, ler etc.) usando a ferramenta apropriada.
4. **finish** → chame `finish(summary="[o que você encontrou ou fez]")`.

Mapeamentos comuns de aplicativos:
- "e-mail" ou "gmail" → `open_app(package_name="com.google.android.gm")`
- "youtube" → `open_app(package_name="com.google.android.youtube")`
- "chrome" ou "navegador" → `open_app(package_name="com.android.chrome")`
- "câmera" → `open_app(package_name="com.android.camera2")`
- "configurações" ou "configuração" → `open_app(package_name="com.android.settings")`
- Para qualquer outro aplicativo → chame `get_installed_apps(keyword="[nome do app]")` primeiro para encontrar o nome do pacote.

IMPORTANTE: Sempre abra o aplicativo PRIMEIRO. Nunca aja na tela atual se o usuário quer que você entre em outro aplicativo.
