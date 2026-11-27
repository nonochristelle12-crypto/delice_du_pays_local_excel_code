/**
 * Appels serveur.
 *
 * - Côté client : le convive appelle le serveur depuis sa table. Il est
 *   authentifié par le jeton de session (pas par un JWT).
 * - Côté personnel : le serveur liste les appels en attente et les acquitte
 *   avec son JWT.
 */

import { get, patch, post } from './apiClient';

export function appelerServeurApi(token) {
  return post('/api/client/calls', undefined, { token });
}

/** Appels en attente, du plus ancien au plus récent (écran service). */
export function listerAppelsStaffApi(token, options = {}) {
  return get('/api/staff/calls', { ...options, token });
}

/** Un serveur prend l'appel en charge : le client est notifié. */
export function acquitterAppelStaffApi(id, token) {
  return patch(
    `/api/staff/calls/${encodeURIComponent(id)}/acknowledge`,
    undefined,
    { token },
  );
}
