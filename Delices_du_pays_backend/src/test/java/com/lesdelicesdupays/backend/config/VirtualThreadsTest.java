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
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.JRE;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.server.context.WebServerApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Vérifie que le serveur HTTP réel sert bien les requêtes sur des threads virtuels (CDC v4 §4.1).
 *
 * <p>On ne teste pas la classe de l'exécuteur Tomcat (fragile et dépendante de l'implémentation) :
 * on appelle une sonde HTTP et on lit la classe du thread qui exécute réellement la requête.
 * C'est la seule preuve qui compte pour le CDC.</p>
 *
 * <p>Le test est limité aux JVM 21+ : les threads virtuels n'existent pas avant Java 21.
 * Sur un poste de développement en JDK 17 il est ignoré ; en CI et sur l'image de production
 * (Java 21) il s'exécute réellement.</p>
 */
@EnabledForJreRange(min = JRE.JAVA_21)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class VirtualThreadsTest {

    @Autowired
    private WebServerApplicationContext context;

    @Test
    @DisplayName("Une requête HTTP réelle est traitée sur un thread virtuel")
    void requeteHttpSurThreadVirtuel() throws Exception {
        int port = context.getWebServer().getPort();
        HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/__test/thread"))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        assertEquals(200, response.statusCode(), "la sonde doit répondre 200, corps : " + response.body());
        assertTrue(response.body().startsWith("java.lang.VirtualThread"),
                "CDC v4 §4.1 : la requête doit être traitée sur un thread virtuel, obtenu : " + response.body());
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class SondeConfiguration {

        @Bean
        SondeThread sondeThread() {
            return new SondeThread();
        }
    }

    /** Sonde minimale : renvoie la classe et le nom du thread qui traite la requête. */
    @RestController
    static class SondeThread {

        @GetMapping(value = "/__test/thread", produces = MediaType.TEXT_PLAIN_VALUE)
        String threadCourant() {
            Thread thread = Thread.currentThread();
            return thread.getClass().getName() + " | " + thread.getName();
        }
    }
}
