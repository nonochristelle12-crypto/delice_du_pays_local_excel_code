package com.lesdelicesdupays.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.ArraySchema;
import io.swagger.v3.oas.models.media.DateTimeSchema;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.security.SecurityScheme;

/**
 * Documentation OpenAPI 3 de l'API.
 * <p>
 * Fusionne les deux apports de la branche DDP-33 :
 * <ul>
 *   <li>le schéma {@code ErrorResponse} commun à toutes les erreurs (apport develop) ;</li>
 *   <li>les deux schémas de sécurité, {@code staffJwt} et {@code clientSession} (apport develop) ;</li>
 *   <li>la description des profils d'accès et le contact (apport branche DDP-33).</li>
 * </ul>
 * Deux adresses sont exposées par springdoc :
 * <ul>
 *   <li>{@code /v3/api-docs} : le document OpenAPI au format JSON ;</li>
 *   <li>{@code /swagger-ui.html} : l'interface Swagger UI pour essayer les routes.</li>
 * </ul>
 * En production, {@code SWAGGER_ENABLED=false} masque ces deux adresses.
 */
@Configuration
public class OpenApiConfig {

    /**
     * Crée la description générale du document OpenAPI.
     *
     * @return le document OpenAPI servi par springdoc
     */
    @Bean // Springdoc lit ce bean pour construire la documentation
    public OpenAPI openAPI() {
        // Format commun de toutes les erreurs de l'API (voir ErrorResponse et ErrorCode)
        Schema<?> errorSchema = new ObjectSchema()
                .addProperty("timestamp", new DateTimeSchema())
                .addProperty("status", new IntegerSchema().description("Statut HTTP"))
                .addProperty("code", new StringSchema()
                        .description("Code d'erreur stable, à utiliser côté frontend (ex : INVALID_ORDER_TRANSITION)"))
                .addProperty("message", new StringSchema().description("Explication lisible par un humain"))
                .addProperty("path", new StringSchema())
                .addProperty("details", new ArraySchema().items(new StringSchema())
                        .description("Détails (ex : un message par champ invalide)"));

        return new OpenAPI()
                .info(new Info()
                        .title("Les Délices du Pays - API")
                        .version("1.0.0")
                        .description("""
                                API de commande en restaurant : client (PWA), serveur, cuisine (KDS) et administration.

                                **Profils d'accès**
                                - PUBLIC : menu publié, santé de l'application, documentation.
                                - CLIENT : `Authorization: Bearer <jeton de session>`, obtenu avec `POST /api/client/session/open`.
                                - STAFF / ADMIN : `Authorization: Bearer <JWT>`, obtenu avec `POST /api/auth/login`.

                                **Développement** : tant que la sécurité est désactivée (`APP_SECURITY_ENABLED=false`),
                                le rôle du personnel est déclaré avec l'en-tête provisoire `X-Staff-Role` (SERVER, COOK ou ADMIN).

                                **Erreurs** : toutes les erreurs ont le format `ErrorResponse` (statut, code stable, message, détails).
                                """)
                        .contact(new Contact().name("Équipe Les Délices du Pays")))
                .components(new Components()
                        .addSecuritySchemes("staffJwt", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT")
                                .description("JWT du personnel (POST /api/auth/login)"))
                        .addSecuritySchemes("clientSession", new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP).scheme("bearer")
                                .description("Jeton de session client (POST /api/client/session/open)"))
                        .addSchemas("ErrorResponse", errorSchema));
    }
}
