package com.lesdelicesdupays.backend.config; // Package des classes de configuration

import org.springframework.beans.factory.annotation.Value; // Permet de lire une valeur écrite dans application.properties
import org.springframework.context.annotation.Configuration; // Indique à Spring que cette classe contient de la configuration
import org.springframework.web.servlet.config.annotation.CorsRegistry; // Registre dans lequel on déclare les règles CORS
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer; // Interface qui permet de personnaliser Spring MVC

/**
 * Autorise le frontend (qui tourne à une autre adresse que l'API) à appeler nos endpoints.
 */
@Configuration // Spring lit cette classe au démarrage et applique les règles qu'elle déclare
public class CorsConfig implements WebMvcConfigurer { // "implements" : on fournit notre version des réglages MVC

    // Lit "app.cors.allowed-origins" dans application.properties ; sinon utilise les deux adresses de développement après les ":"
    @Value("${app.cors.allowed-origins:http://localhost:5173,http://localhost:3000}")
    private String[] allowedOrigins; // Liste des adresses de frontends autorisés (Spring découpe le texte sur les virgules)

    @Override // On remplace la méthode de l'interface WebMvcConfigurer par la nôtre
    public void addCorsMappings(CorsRegistry registry) { // Spring appelle cette méthode au démarrage pour récupérer nos règles
        registry.addMapping("/api/**") // Les règles s'appliquent à toutes les URLs qui commencent par /api/
                .allowedOrigins(allowedOrigins) // Seules ces adresses de frontend ont le droit d'appeler l'API
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS") // Méthodes HTTP autorisées (PATCH est indispensable pour DDP-18)
                .allowedHeaders("*") // Tous les en-têtes sont acceptés (Content-Type, plus tard Authorization)
                .maxAge(3600); // Le navigateur mémorise ces règles 3600 secondes (1 h) avant de les redemander
    }
}