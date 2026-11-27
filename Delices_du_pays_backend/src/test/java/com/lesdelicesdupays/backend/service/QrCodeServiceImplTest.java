package com.lesdelicesdupays.backend.service;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.util.Arrays;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.lesdelicesdupays.backend.service.implementation.QrCodeServiceImpl;

/**
 * Tests de la génération des QR codes (DDP-41 / US-32).
 * <p>
 * On vérifie trois choses : l'image est un vrai PNG décodable, elle a la taille demandée,
 * et les entrées invalides sont refusées.
 */
class QrCodeServiceImplTest {

    private final QrCodeServiceImpl service = new QrCodeServiceImpl();

    private static final byte[] SIGNATURE_PNG = { (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A };

    @Test
    @DisplayName("Le QR code produit est une image PNG valide de la taille demandée")
    void qrCodePngValide() throws Exception {
        byte[] png = service.genererPng("http://localhost:5173/t/4", 320);

        assertEquals(8, SIGNATURE_PNG.length);
        assertArrayEquals(SIGNATURE_PNG, Arrays.copyOf(png, 8), "l'image doit commencer par la signature PNG");

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertTrue(image != null, "l'image doit être décodable");
        assertEquals(320, image.getWidth());
        assertEquals(320, image.getHeight());
    }

    @Test
    @DisplayName("Un contenu vide est refusé")
    void contenuVideRefuse() {
        IllegalArgumentException erreur = assertThrows(IllegalArgumentException.class,
                () -> service.genererPng("   ", 320));
        assertTrue(erreur.getMessage().contains("vide"));
    }

    @Test
    @DisplayName("Une taille hors bornes est refusée")
    void tailleHorsBornesRefusee() {
        assertThrows(IllegalArgumentException.class, () -> service.genererPng("http://localhost/t/1", 20));
        assertThrows(IllegalArgumentException.class, () -> service.genererPng("http://localhost/t/1", 5000));
    }
}
