/**
 * Session client (table) — ouverture, reprise et persistance.
 *
 * Le backend renvoie un jeton opaque à l'ouverture (`POST /api/client/session/open`).
 * Ce jeton n'est PAS un JWT : il ne se décode pas et ne donne accès qu'aux
 * routes `/api/client/**`. Il est conservé en `sessionStorage` et renvoyé en
 * `Authorization: Bearer <jeton>`.
 *
 * Règle importante : après un rechargement, on reprend la session avec
 * `GET /api/client/session/authenticate` ; on ne rappelle jamais `open`, qui
 * créerait une session fantôme supplémentaire pour la même table.
 */

import { ErreurApi, get, post } from './apiClient';
import { normaliserNumeroTable } from './tableModel';

const CLE_SESSION_CLIENT = 'delices-session-client';

function estSessionValide(session) {
  return Boolean(
    session &&
      typeof session.id === 'string' &&
      typeof session.token === 'string' &&
      session.token.length > 0 &&
      normaliserNumeroTable(session.tableNumber),
  );
}

export function chargerSessionClient() {
  try {
    const brut = window.sessionStorage.getItem(CLE_SESSION_CLIENT);
    if (!brut) return null;

    const session = JSON.parse(brut);
    if (!estSessionValide(session)) {
      window.sessionStorage.removeItem(CLE_SESSION_CLIENT);
      return null;
    }

    return {
      ...session,
      tableNumber: normaliserNumeroTable(session.tableNumber),
    };
  } catch {
    return null;
  }
}

export function sauvegarderSessionClient(session) {
  try {
    window.sessionStorage.setItem(CLE_SESSION_CLIENT, JSON.stringify(session));
  } catch {
    /* Stockage de session indisponible : la session reste en mémoire. */
  }
}

export function effacerSessionClient() {
  try {
    window.sessionStorage.removeItem(CLE_SESSION_CLIENT);
  } catch {
    /* Rien à nettoyer. */
  }
}

/**
 * Ouvre une nouvelle session sur la table demandée.
 * Renvoie `{ id, token, tableId, tableNumber, openedAt }`.
 */
export async function ouvrirSessionClient(tableNumber) {
  const numero = normaliserNumeroTable(tableNumber);
  if (!numero) {
    throw new ErreurApi(`La table ${tableNumber} n'existe pas.`, {
      statut: 400,
      code: 'TABLE_INVALIDE',
    });
  }

  const donnees = await post('/api/client/session/open', {
    tableNumber: Number(numero),
  });

  if (!donnees?.token) {
    throw new ErreurApi("Le serveur n'a pas renvoyé de jeton de session.", {
      code: 'SESSION_INVALIDE',
    });
  }

  return {
    id: donnees.id,
    token: donnees.token,
    tableId: donnees.tableId,
    tableNumber: numero,
    openedAt: donnees.openedAt,
  };
}

/**
 * Reprend une session existante et met à jour sa dernière activité.
 * Renvoie la réponse brute (`id`, `tableId`, `status`, `openedAt`,
 * `lastActivityAt`) ; l'appelant conserve le `tableNumber` local.
 */
export async function authentifierSessionClient(token) {
  if (!token) {
    throw new ErreurApi('Jeton de session manquant.', {
      statut: 401,
      code: 'UNAUTHORIZED',
    });
  }

  return get(
    `/api/client/session/authenticate?token=${encodeURIComponent(token)}`,
  );
}
