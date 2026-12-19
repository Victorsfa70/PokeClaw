---
id: open_and_search
name: Abrir aplicativo e pesquisar
triggers:
  - "search"
  - "find"
  - "look up"
  - "look for"
  - "pesquisar"
  - "pesquise"
  - "buscar"
  - "procure"
  - "encontrar"
  - "localizar"
---

Quando o usuário quiser pesquisar algo dentro de um aplicativo:

1. **open_app** → chame `open_app(package_name="[app]")` para abrir o aplicativo PRIMEIRO. NÃO pule esta etapa.
2. **get_screen_info** → veja o que aparece na tela depois que o aplicativo abrir.
3. **find_and_tap** → chame `find_and_tap(text="Search")` para tocar na barra ou no ícone de pesquisa.
4. **input_text** → chame `input_text(text="[consulta]")` para digitar o que será pesquisado.
5. **system_key** → chame `system_key(key="enter")` para iniciar a pesquisa.
6. **get_screen_info** → leia os resultados.
7. **finish** → chame `finish(summary="[descreva o que encontrou]")`.

Se o usuário disser "pesquise [app] por [consulta]":
- app = nome do aplicativo (YouTube, Chrome, Play Store etc.)
- consulta = o que deve ser pesquisado.

IMPORTANTE: Sempre abra o aplicativo PRIMEIRO (etapa 1). Nunca digite na tela atual sem abrir o aplicativo desejado.
