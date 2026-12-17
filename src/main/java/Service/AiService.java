package com.example.crochet.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Service
public class AiService {

    @Value("${gemini.api.key}")
    private String apiKey;

    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Passo 1: Envia a foto da receita (Base64) para o Gemini ler e descrever a peça.
     */
    public String readCrochetPattern(String base64Image) {
        try {
            String url = "https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash-lite:generateContent?key=" + apiKey;

            String prompt = """
                    Analise esta imagem de uma receita de crochê (pode ser texto com abreviações como pb, pa, aum, dim, ou um gráfico).
                    Descreva em português, de forma clara e detalhada:
                    1. Que peça é essa (ex: amigurumi de urso, sousplat redondo, bolsa, quadradinho da vovó).
                    2. Qual o formato final e os detalhes principais.
                    3. Tipo de ponto predominante e cores sugeridas (se não houver cor, sugira uma combinação harmônica).
                    Seja objetivo para que essa descrição possa ser usada para gerar uma imagem realista da peça pronta.
                    """;

            // Monta o JSON no formato exigido pela API do Gemini
            Map<String, Object> requestBody = Map.of(
                    "contents", List.of(
                            Map.of("parts", List.of(
                                    Map.of("text", prompt),
                                    Map.of("inline_data", Map.of(
                                            "mime_type", "image/jpeg",
                                            "data", base64Image
                                    ))
                            ))
                    )
            );

            String jsonBody = objectMapper.writeValueAsString(requestBody);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new RuntimeException("Erro na API do Gemini: " + response.statusCode() + " - " + response.body());
            }

            JsonNode root = objectMapper.readTree(response.body());
            return root.path("candidates")
                    .get(0)
                    .path("content")
                    .path("parts")
                    .get(0)
                    .path("text")
                    .asText();

        } catch (Exception e) {
            throw new RuntimeException("Falha ao ler a receita de crochê com o Gemini", e);
        }
    }

    /**
     * Passo 2: Usa a descrição da peça para gerar uma foto realista usando o Imagen.
     * Retorna a imagem em formato Data URL (Base64 pronto para o app Android exibir).
     */
    public String generatePreviewImage(String patternDescription) {
        try {
            // 1. Limpa quebras de linha, barras (/) e caracteres que quebram a URL do Pollinations
            String cleanDesc = patternDescription
                    .replaceAll("[\\r\\n/\\\\#?&]+", " ")
                    .replaceAll("[^a-zA-Z0-9À-ÿ ,.-]", "")
                    .trim();

            // Encurta para manter a URL leve
            if (cleanDesc.length() > 250) {
                cleanDesc = cleanDesc.substring(0, 250);
            }

            String imagePrompt = "Studio photo of a handmade crochet piece: " + cleanDesc;

            // 2. Codifica e troca '+' por '%20' (obrigatório em path de URL)
            String encodedPrompt = java.net.URLEncoder.encode(imagePrompt, java.nio.charset.StandardCharsets.UTF_8)
                    .replace("+", "%20");

            String url = "https://image.pollinations.ai/prompt/" + encodedPrompt + "?width=768&height=768&nologo=true&seed=42";

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", "Mozilla/5.0")
                    .GET()
                    .build();

            HttpResponse<byte[]> response = httpClient.send(request, HttpResponse.BodyHandlers.ofByteArray());

            if (response.statusCode() != 200) {
                System.err.println("Falha Pollinations HTTP " + response.statusCode() + " - URL: " + url);
                // Retorna vazio em vez de quebrar com erro 500, assim o app ainda mostra a descrição
                return "";
            }

            String base64GeneratedImage = java.util.Base64.getEncoder().encodeToString(response.body());
            return "data:image/jpeg;base64," + base64GeneratedImage;

        } catch (Exception e) {
            System.err.println("Erro ao gerar prévia: " + e.getMessage());
            return "";
        }
    }
}
