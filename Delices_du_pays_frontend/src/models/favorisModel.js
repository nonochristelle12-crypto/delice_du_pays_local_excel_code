export const CLE_FAVORIS = 'delices-favoris';

/** Identifiants des plats favoris, persistés dans le navigateur. */
export function chargerFavoris() {
  try {
    const brut = window.localStorage.getItem(CLE_FAVORIS);
    if (!brut) return [];

    const donnees = JSON.parse(brut);
    if (!Array.isArray(donnees)) return [];

    return donnees.filter((id) => typeof id === 'string');
  } catch {
    return [];
  }
}

export function sauvegarderFavoris(favoris) {
  try {
    window.localStorage.setItem(CLE_FAVORIS, JSON.stringify(favoris));
  } catch {
    /* Stockage local indisponible : les favoris restent en mémoire. */
  }
}
