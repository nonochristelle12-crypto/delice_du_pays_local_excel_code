package com.lesdelicesdupays.backend.service.implementation;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;

import com.lesdelicesdupays.backend.service.interfaces.QrCodeService;

/**
 * Génération des QR codes avec zxing (DDP-41 / US-32).
 * <p>
 * Correction d'erreur niveau M (~15 %) : le QR reste lisible si la plastification
 * est légèrement rayée ou si l'impression est un peu floue.
 */
@Service
public class QrCodeServiceImpl implements QrCodeService {

    private static final String FORMAT_PNG = "PNG";
    private static final String ENCODAGE = "UTF-8";

    @Override
    public byte[] genererPng(String contenu, int taille) {
        if (contenu == null || contenu.isBlank()) {
            throw new IllegalArgumentException("Le contenu du QR code ne peut pas être vide.");
        }
        if (taille < TAILLE_MIN || taille > TAILLE_MAX) {
            throw new IllegalArgumentException(
                    "La taille du QR code doit être comprise entre " + TAILLE_MIN + " et " + TAILLE_MAX + " pixels.");
        }

        Map<EncodeHintType, Object> options = new EnumMap<>(EncodeHintType.class);
        options.put(EncodeHintType.CHARACTER_SET, ENCODAGE);
        options.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        options.put(EncodeHintType.MARGIN, 2); // marge blanche : indispensable pour la lecture

        try {
            BitMatrix matrice = new QRCodeWriter().encode(contenu, BarcodeFormat.QR_CODE, taille, taille, options);
            ByteArrayOutputStream sortie = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrice, FORMAT_PNG, sortie);
            return sortie.toByteArray();
        } catch (WriterException e) {
            throw new IllegalStateException("Impossible d'encoder le QR code.", e);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'écrire l'image PNG du QR code.", e);
        }
    }
}
