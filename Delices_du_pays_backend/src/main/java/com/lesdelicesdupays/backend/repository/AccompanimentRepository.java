package com.lesdelicesdupays.backend.repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.lesdelicesdupays.backend.model.Accompaniment;

/**
 * Repository Spring Data MongoDB pour l'entité Accompaniment (collection "accompaniments").
 */
public interface AccompanimentRepository extends MongoRepository<Accompaniment, UUID> {

    // Gestion (cuisinier, admin) et menu client : tous les accompagnements non archivés
    List<Accompaniment> findByDeletedFalse();

    // Synchronisation hors-ligne : accompagnements modifiés depuis une date (y compris archivés, pour les tombstones)
    List<Accompaniment> findByUpdatedAtAfter(Instant since);
}
