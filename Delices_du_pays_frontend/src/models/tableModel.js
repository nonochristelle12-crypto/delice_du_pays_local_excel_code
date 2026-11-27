/**
 * Modèle « table » — métadonnées d'affichage et persistance locale.
 *
 * L'API ne publie pas encore la liste des tables : seuls les numéros 1 à 9
 * existent côté backend. Les noms, capacités et serveurs ci-dessous sont donc
 * des informations de présentation locales ; le numéro, lui, est la seule
 * donnée envoyée au serveur (`POST /api/client/session/open`).
 */

export const TABLES = Object.freeze([
  Object.freeze({
    numero: '01',
    nom: 'Salon Climatisé',
    capacite: 4,
    zone: 'salon',
    serveur: 'Paul',
  }),
  Object.freeze({
    numero: '02',
    nom: 'Terrasse',
    capacite: 2,
    zone: 'terrasse',
    serveur: 'Chantal',
  }),
  Object.freeze({
    numero: '03',
    nom: 'Salle Principale',
    capacite: 2,
    zone: 'salle',
    serveur: 'Armand',
  }),
  Object.freeze({
    numero: '04',
    nom: 'Salle Principale',
    capacite: 2,
    zone: 'salle',
    serveur: 'Chantal',
  }),
  Object.freeze({
    numero: '05',
    nom: 'Banquette Royale',
    capacite: 6,
    zone: 'salle',
    serveur: 'Paul',
  }),
  Object.freeze({
    numero: '06',
    nom: 'Terrasse',
    capacite: 4,
    zone: 'terrasse',
    serveur: 'Mireille',
  }),
  Object.freeze({
    numero: '07',
    nom: 'Salon Privé',
    capacite: 4,
    zone: 'salon',
    serveur: 'Armand',
  }),
  Object.freeze({
    numero: '08',
    nom: 'Salle Principale',
    capacite: 4,
    zone: 'salle',
    serveur: 'Paul',
  }),
  Object.freeze({
    numero: '09',
    nom: 'Banquette Royale',
    capacite: 6,
    zone: 'salle',
    serveur: 'Chantal',
  }),
]);

export const TABLE_PAR_DEFAUT = TABLES[0];

const CLE_TABLE = 'delices-table';

/**
 * Normalise un numéro de table (chaîne, nombre, « 3 », « 03 ») vers la forme
 * d'affichage à deux chiffres. Renvoie `null` hors de la plage 1–9.
 */
export function normaliserNumeroTable(valeur) {
  const nombre = Number(valeur);
  if (!Number.isInteger(nombre) || nombre < 1 || nombre > 9) return null;
  return String(nombre).padStart(2, '0');
}

export function getTableByNumero(numero) {
  const normalise = normaliserNumeroTable(numero);
  if (!normalise) return null;
  return TABLES.find((table) => table.numero === normalise) ?? null;
}

/** Numéro attendu par l'API (entier). */
export function numeroApiTable(table) {
  return Number(table?.numero);
}

export function chargerTable() {
  try {
    const valeur = window.localStorage.getItem(CLE_TABLE);
    if (!valeur) return null;
    const donnees = JSON.parse(valeur);
    return getTableByNumero(donnees?.numero) ?? null;
  } catch {
    return null;
  }
}

export function sauvegarderTable(table) {
  try {
    window.localStorage.setItem(CLE_TABLE, JSON.stringify(table));
  } catch {
    /* Stockage local indisponible : la sélection reste en mémoire. */
  }
}
