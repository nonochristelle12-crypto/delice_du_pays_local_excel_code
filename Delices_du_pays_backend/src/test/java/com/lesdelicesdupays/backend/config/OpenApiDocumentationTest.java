package com.lesdelicesdupays.backend.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.web.server.context.WebServerApplicationContext;

/**
 * Vérifie que la documentation OpenAPI est réellement servie (DDP-33 / US-24).
 * <p>
 * Le test démarre le serveur HTTP et appelle les deux adresses exposées par springdoc :
 * le document JSON et l'interface Swagger UI. C'est la preuve que la dépendance est
 * correctement branchée, au-delà de la simple présence dans le {@code pom.xml}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OpenApiDocumentationTest {

    @Autowired
    private WebServerApplicationContext context;

    @Test
    @DisplayName("GET /v3/api-docs renvoie un document OpenAPI qui contient les routes de l'API")
    void documentOpenApiDisponible() throws Exception {
        HttpResponse<String> response = appeler("/v3/api-docs");

        assertEquals(200, response.statusCode(), "corps : " + response.body());
        assertTrue(response.body().contains("\"openapi\""), "le document doit déclarer sa version OpenAPI");
        assertTrue(response.body().contains("/api/menu"), "le menu public doit être documenté");
        assertTrue(response.body().contains("/api/auth/login"), "la connexion du personnel doit être documentée");
        assertTrue(response.body().contains("/api/admin/tables"), "l'administration des tables doit être documentée");
        assertTrue(response.body().contains("/api/staff/menu"), "le menu côté staff (DDP-65) doit être documenté");
        assertTrue(response.body().contains("staffJwt"), "le schéma de sécurité JWT du personnel doit être déclaré");
        assertTrue(response.body().contains("clientSession"), "le schéma de sécurité du jeton de session client doit être déclaré");
        assertTrue(response.body().contains("ErrorResponse"), "le format d'erreur commun doit être documenté");
    }

    @Test
    @DisplayName("GET /swagger-ui.html redirige vers l'interface Swagger UI")
    void interfaceSwaggerDisponible() throws Exception {
        HttpResponse<String> response = appeler("/swagger-ui.html");

        assertTrue(response.statusCode() == 302 || response.statusCode() == 200,
                "Swagger UI doit répondre 200 ou rediriger (302), obtenu : " + response.statusCode());
    }

    private HttpResponse<String> appeler(String chemin) throws Exception {
        int port = context.getWebServer().getPort();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + chemin))
                .timeout(Duration.ofSeconds(20))
                .GET()
                .build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
