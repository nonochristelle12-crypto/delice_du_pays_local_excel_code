/**
 * Modèle « Créer un plat » — espace Direction.
 * Fiche technique culinaire : champs du formulaire, accompagnements,
 * options de service et suivi des plats récents. Aucun backend : tout est
 * simulé localement. Aucune dépendance à React ni à l'affichage.
 */

import { formatPrix } from './platModel';
import { STATUTS_PLAT, getPlatsMenu } from './gestionMenuModel';

/** Catégories proposées à la création d'un plat. */
export const CATEGORIES_CREATION = Object.freeze([
  'Plats du Terroir',
  'Grillades & Poissons',
  'Entrées',
  'Accompagnements',
  'Boissons',
]);

/** Accompagnements disponibles (sélection multiple). */
export const ACCOMPAGNEMENTS_DISPONIBLES = Object.freeze([
  'Miondo',
  'Bobolo',
  'Plantains mûrs',
  'Manioc vapeur',
  "Frites d'aloco",
]);

/** Accompagnements cochés par défaut dans la fiche. */
const ACCOMPAGNEMENTS_PRESELECTIONNES = Object.freeze([
  'Miondo',
  'Plantains mûrs',
]);

/** Accompagnement personnalisé déjà présent (démo). */
const ACCOMPAGNEMENTS_PERSONNALISES = Object.freeze([
  Object.freeze({ nom: "Frites d'igname", prix: '1 000' }),
]);

/** Options de service (cases à cocher). */
export const OPTIONS_SERVICE = Object.freeze([
  Object.freeze({ id: 'piment', libelle: 'Piment séparé' }),
  Object.freeze({ id: 'signature', libelle: 'Plat signature' }),
]);

/** Valeurs initiales de la fiche technique. */
export const CHAMPS_INITIAUX = Object.freeze({
  nom: 'Ndolé Royal Crevettes & Viande Fumée',
  categorie: 'Plats du Terroir',
  prix: '8 500',
  description:
    'Feuilles de ndolé mijotées aux arachides fraîches, crevettes géantes et bœuf fumé.',
  temps: '20 min',
});

/** Plats affichés dans « Propositions & Plats récents ». */
const IDS_PLATS_RECENTS = ['poulet-dg', 'ndole-royal', 'taro-sauce-jaune'];

/** Action de rupture proposée selon le statut du plat récent. */
const ACTION_RECENT = Object.freeze({
  actif: Object.freeze({ libelle: 'Déclarer rupture', ton: 'danger' }),
  epuise: Object.freeze({ libelle: 'Réactiver', ton: 'sage' }),
});

export function getAccompagnementsPreselectionnes() {
  return [...ACCOMPAGNEMENTS_PRESELECTIONNES];
}

export function getAccompagnementsPersonnalises() {
  return ACCOMPAGNEMENTS_PERSONNALISES.map((item, index) => ({
    id: `perso-${index}`,
    nom: item.nom,
    prix: item.prix,
    nouveau: true,
  }));
}

/** Derniers plats du catalogue, du plus ancien au plus récent. */
export function getPlatsRecents() {
  const catalogue = getPlatsMenu();
  return IDS_PLATS_RECENTS.map((id) =>
    catalogue.find((plat) => plat.id === id),
  )
    .filter(Boolean)
    .map((plat) => ({ ...plat }));
}

/** Met en forme une saisie de prix : « 8500 » → « 8 500 ». */
export function formaterPrixSaisie(valeur) {
  const chiffres = String(valeur ?? '').replace(/\D/g, '');
  return chiffres ? formatPrix(chiffres) : '';
}

/** Statut obtenu en basculant la rupture d'un plat. */
export function statutApresRupture(statut) {
  return statut === 'epuise' ? 'actif' : 'epuise';
}

export function messageRupture(statutCible) {
  return statutCible === 'actif'
    ? 'réactivé et republié sur la carte.'
    : 'déclaré en rupture de stock.';
}

/** Enrichit un plat récent pour l'affichage. */
export function decorerPlatRecent(plat) {
  const statut = STATUTS_PLAT[plat.statut] ?? STATUTS_PLAT.actif;
  const action = ACTION_RECENT[plat.statut] ?? null;

  return {
    ...plat,
    prixAffiche: formatPrix(plat.prix),
    statutLibelle: statut.libelle,
    statutTon: statut.ton,
    epuise: plat.statut === 'epuise',
    actionLibelle: action?.libelle ?? null,
    actionTon: action?.ton ?? null,
  };
}
