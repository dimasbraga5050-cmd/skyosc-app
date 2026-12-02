# SkyOSC — casca Android (WebView)

Aplicativo Android mínimo que abre o SkyOSC (uniGUI) em tela cheia, com o botão
Voltar controlado pelo JavaScript da própria página.

## O que já está implementado

| Recurso | Onde |
|---|---|
| Abre a URL configurada | `res/values/strings.xml` → `skyosc_url` |
| Voltar entregue ao JavaScript (`window.skyoscVoltar`) | `MainActivity.kt` → `OnBackPressedCallback` |
| Se a página não tratar, o app vai para segundo plano (não fecha) | `moveTaskToBack(true)` |
| Foto do chamado (`<input type="file" capture>`) | `onShowFileChooser` + câmera/galeria |
| Downloads (`UniSession.SendFile`, ex.: calendário .ics) | `DownloadListener` + `DownloadManager` com cookies |
| Sessão uniGUI / "Mantenha-me conectado" | `CookieManager` + `domStorageEnabled` |
| HTTP em rede interna | `res/xml/network_security_config.xml` |
| Não recarrega em rotação/multitarefa | `configChanges` no manifest |

## Como gerar o APK

Pré-requisitos em qualquer PC: **Android Studio** (gratuito). Ele baixa sozinho o
JDK, o Gradle e o Android SDK.

1. Abra o Android Studio → **Open** → selecione esta pasta (`skyosc-app`).
2. Se ele reclamar que falta o Gradle wrapper: no terminal do próprio Android
   Studio, rode `gradle wrapper` (ou aceite a sugestão de sincronizar com o
   Gradle embutido).
3. Ajuste o endereço do servidor em `app/src/main/res/values/strings.xml`:
   ```xml
   <string name="skyosc_url">http://192.168.15.8:3085</string>
   ```
4. **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
5. O arquivo sai em `app/build/outputs/apk/debug/app-debug.apk`.
6. Copie para o celular e instale (é preciso permitir "instalar de fontes
   desconhecidas").

Para assinar uma versão de distribuição: **Build → Generate Signed Bundle / APK**.

## Como a página conversa com o app

No `u_Frm_Mob_Menu_Inicial.pas` foi criada a função:

```js
window.skyoscVoltar = function () { ... return true/false; }
```

- `true` → a página tratou o Voltar (voltou de tela, abriu "Cadastro em
  andamento", etc.).
- `false` → a página não tinha o que fazer, e o app decide (minimiza).

O app chama essa função via `evaluateJavascript` a cada toque no Voltar. Se a
função não existir (build antigo do servidor), ele cai no comportamento padrão:
`canGoBack()` → `goBack()`, senão minimiza.

## Limitações conhecidas

- A foto usa a câmera do aparelho via `ACTION_IMAGE_CAPTURE`; em aparelhos sem
  app de câmera compatível, só a galeria aparece.
- Downloads vão para a pasta **Downloads** do aparelho.
- O endereço é HTTP em rede interna; para usar HTTPS basta trocar a URL e
  ajustar `network_security_config.xml`.
- Não há ícone próprio (usa o ícone genérico do sistema). Para trocar, coloque
  um `mipmap` e aponte `android:icon` no manifest.
