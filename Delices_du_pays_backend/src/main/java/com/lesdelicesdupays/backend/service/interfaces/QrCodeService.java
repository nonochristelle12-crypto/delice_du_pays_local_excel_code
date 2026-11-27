package com.lesdelicesdupays.backend.service.interfaces;

/**
 * Génération des images de QR code (DDP-41 / US-32).
 * <p>
 * Le service ne connaît pas les tables : il encode une chaîne (l'adresse à ouvrir)
 * en une image PNG lisible par un téléphone.
 */
public interface QrCodeService {

    /** Taille par défaut de l'image, en pixels (carré). */
    int TAILLE_PAR_DEFAUT = 320;

    /** Taille minimale acceptée, en pixels. */
    int TAILLE_MIN = 96;

    /** Taille maximale acceptée, en pixels. */
    int TAILLE_MAX = 1024;

    /**
     * Encode une chaîne en QR code et renvoie l'image PNG.
     *
     * @param contenu texte à encoder (adresse du frontend pour une table)
     * @param taille  côté de l'image en pixels, entre {@value #TAILLE_MIN} et {@value #TAILLE_MAX}
     * @return les octets de l'image PNG
     * @throws IllegalArgumentException si le contenu est vide ou la taille hors bornes
     */
    byte[] genererPng(String contenu, int taille);
}
