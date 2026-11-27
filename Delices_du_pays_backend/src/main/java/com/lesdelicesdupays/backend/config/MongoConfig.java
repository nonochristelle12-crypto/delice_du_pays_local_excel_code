package com.lesdelicesdupays.backend.config;

import org.springframework.context.annotation.Configuration;// Indique à Spring que cette classe contient de la configuration
import org.springframework.data.mongodb.config.EnableMongoAuditing;// Active le remplissage automatique de @LastModifiedDate

/**
 * Configuration de Spring Data MongoDB.
 */
@Configuration // Spring lit cette classe au démarrage et applique ce qu'elle déclare
@EnableMongoAuditing // Active l'audit : Spring renseigne tout seul le champ updatedAt à chaque sauvegarde
public class MongoConfig {

}
