/**
 * Client HTTP unique de l'application.
 *
 * Toute requête vers le backend passe par ce module : URL de base, en-tête
 * d'authentification, sérialisation JSON et lecture du format d'erreur unique
 * de l'API (`{ status, code, message, path, details }`).
 *
 * Aucune logique métier ici : les modèles (menu, personnel, commandes…)
 * appellent `requeteApi` et interprètent les données.
 */

/**
 * Base des appels API.
 *
 * Vide par défaut = **même origine** : le proxy Vite (`/api`, `/kds`) relaie
 * vers le backend en dev et en preview, et nginx fait de même en production.
 * C'est indispensable pour ouvrir l'app depuis un téléphone (IP locale ou
 * tunnel HTTPS) : `localhost:8080` pointerait vers le téléphone lui-même, et
 * un appel direct au backend serait bloqué par le CORS ou le mixed content.
 *
 * `VITE_API_URL` ne sert qu'au cas où le backend est sur une autre origine.
 */
const URL_API = (import.meta.env.VITE_API_URL ?? '').replace(/\/+$/, '');

/** Erreur normalisée renvoyée par l'API ou par le réseau. */
export class ErreurApi extends Error {
  constructor(message, { statut = 0, code = 'NETWORK_ERROR', details = [], chemin = '' } = {}) {
    super(message);
    this.name = 'ErreurApi';
    this.statut = statut;
    this.code = code;
    this.details = Array.isArray(details) ? details : [];
    this.chemin = chemin;
  }
}

export function getUrlApi() {
  return URL_API;
}

async function lireCorps(reponse) {
  const texte = await reponse.text();
  if (!texte) return null;

  try {
    return JSON.parse(texte);
  } catch {
    return texte;
  }
}

/**
 * Exécute une requête sur l'API.
 *
 * @param {string} chemin Chemin relatif (`/api/menu`) ou URL absolue.
 * @param {object} [options]
 * @param {string} [options.methode='GET']
 * @param {object} [options.corps] Corps JSON sérialisé automatiquement.
 * @param {string} [options.token] Jeton envoyé en `Authorization: Bearer`.
 * @param {AbortSignal} [options.signal] Annulation (démontage, timeout…).
 * @param {object} [options.entetes] En-têtes supplémentaires.
 */
export async function requeteApi(
  chemin,
  { methode = 'GET', corps, token, signal, entetes = {} } = {},
) {
  const url = /^https?:\/\//i.test(chemin) ? chemin : `${URL_API}${chemin}`;
  const headers = { Accept: 'application/json', ...entetes };

  if (corps !== undefined) {
    headers['Content-Type'] = 'application/json';
  }
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }

  let reponse;
  try {
    reponse = await fetch(url, {
      method: methode,
      headers,
      body: corps === undefined ? undefined : JSON.stringify(corps),
      signal,
    });
  } catch (erreur) {
    if (erreur?.name === 'AbortError') throw erreur;
    throw new ErreurApi(
      "Impossible de joindre le serveur. Vérifiez que le backend est démarré.",
      { code: 'NETWORK_ERROR', chemin },
    );
  }

  const donnees = await lireCorps(reponse);

  if (!reponse.ok) {
    const message =
      (donnees && typeof donnees === 'object' && donnees.message) ||
      `Erreur HTTP ${reponse.status}`;

    throw new ErreurApi(message, {
      statut: reponse.status,
      code:
        (donnees && typeof donnees === 'object' && donnees.code) ||
        'HTTP_ERROR',
      details: donnees && typeof donnees === 'object' ? donnees.details : [],
      chemin,
    });
  }

  return donnees;
}

export function get(chemin, options = {}) {
  return requeteApi(chemin, { ...options, methode: 'GET' });
}

export function post(chemin, corps, options = {}) {
  return requeteApi(chemin, { ...options, methode: 'POST', corps });
}

export function patch(chemin, corps, options = {}) {
  return requeteApi(chemin, { ...options, methode: 'PATCH', corps });
}

export function put(chemin, corps, options = {}) {
  return requeteApi(chemin, { ...options, methode: 'PUT', corps });
}

export function supprimer(chemin, options = {}) {
  return requeteApi(chemin, { ...options, methode: 'DELETE' });
}
