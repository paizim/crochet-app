# CrochetApp - Leitor e Visualizador de Receitas de Crochê com IA

Aplicação full-stack que permite fotografar receitas de crochê pelo celular, interpretá-las com Inteligência Artificial e exibir uma prévia visual da peça pronta junto com a descrição detalhada.

## Tecnologias Utilizadas
* **Back-end:** Java, Spring Boot (porta 8080), Jackson
* **Front-end Mobile:** Android (Kotlin), Jetpack Compose, Material 3, Retrofit, OkHttp
* **IA de Visão/Texto:** Google Gemini API (`gemini-3.5-flash-lite`)
* **IA de Geração de Imagem:** Pollinations.ai

## Como funciona
1. O app captura a foto da receita pela câmera nativa e envia via `POST /api/crochet/analyze`.
2. O back-end envia a imagem para o Gemini interpretar os pontos e gerar a descrição.
3. A partir da descrição, o Pollinations.ai gera uma prévia visual da peça em Base64.
4. O aplicativo exibe a imagem e o texto descritivo na tela.

## Como rodar
1. **Back-end:** Adicione sua chave em `src/main/resources/application.properties` (`gemini.api.key=SUA_CHAVE`) e execute `CrochetApplication.java`.
2. **Android:** Em `CrochetApi.kt`, ajuste `BASE_URL` para `http://10.0.2.2:8080/` (emulador) ou `http://SEU_IPV4:8080/` (celular na mesma rede Wi-Fi) e execute o app.
