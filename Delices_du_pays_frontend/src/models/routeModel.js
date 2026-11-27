/**
 * Lecture de la route cible des QR codes : `/t/{numéro}`.
 *
 * L'application reste pilotée par état (pas de routeur externe) ; l'URL sert
 * uniquement à ouvrir la bonne table au chargement et à refléter la table
 * active. La convention `/t/{numéro}` est celle déjà encodée dans les QR du
 * backend : ne pas la changer sans régénérer les QR.
 */

const ROUTE_TABLE = /^\/t\/(\d+)\/?$/;

export function lireNumeroTableDepuisUrl(
  chemin = window.location.pathname,
) {
  const correspondance = ROUTE_TABLE.exec(String(chemin ?? ''));
  return correspondance ? correspondance[1] : null;
}

/** Reflète la table active dans l'URL, sans ajouter d'entrée d'historique. */
export function mettreAJourUrlTable(numero) {
  const nombre = Number(numero);
  if (!Number.isInteger(nombre) || nombre < 1) return;

  const cible = `/t/${nombre}`;
  if (window.location.pathname !== cible) {
    window.history.replaceState(null, '', cible);
  }
}

/** Revient à l'URL racine (écran de choix de table). */
export function revenirUrlAccueil() {
  if (window.location.pathname !== '/') {
    window.history.replaceState(null, '', '/');
  }
}
