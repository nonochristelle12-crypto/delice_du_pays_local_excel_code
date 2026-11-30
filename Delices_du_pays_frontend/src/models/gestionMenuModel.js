/**
 * Modèle « Gestion du Menu » — espace Direction.
 * Aucun backend : le catalogue, ses statuts de disponibilité et les
 * transitions de statut sont simulés localement. Aucune dépendance à
 * React ni à l'affichage.
 */

import crevettes from '../assets/images/crevettes.jpg';
import feuille from '../assets/images/feuille.jpg';
import poisson from '../assets/images/poisson.jpg';
import poulet from '../assets/images/poulet.jpg';

/** Statuts de disponibilité d'un plat, avec leur ton d'affichage. */
export const STATUTS_PLAT = Object.freeze({
  attente: Object.freeze({
    id: 'attente',
    libelle: 'En attente gérant',
    ton: 'amber',
  }),
  actif: Object.freeze({ id: 'actif', libelle: 'Actif', ton: 'sage' }),
  epuise: Object.freeze({ id: 'epuise', libelle: 'Épuisé', ton: 'crimson' }),
});

/** Transition proposée depuis chaque statut (libellé + ton du bouton). */
const ACTIONS_STATUT = Object.freeze({
  attente: Object.freeze({ libelle: 'Valider', cible: 'actif', ton: 'sage' }),
  actif: Object.freeze({
    libelle: 'Déclarer rupture',
    cible: 'epuise',
    ton: 'danger',
  }),
  epuise: Object.freeze({
    libelle: 'Réactiver',
    cible: 'actif',
    ton: 'sombre',
  }),
});

/** Filtres de statut du bandeau. */
export const FILTRES_STATUT = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous les statuts' }),
  Object.freeze({ id: 'actif', libelle: 'Actifs' }),
  Object.freeze({ id: 'attente', libelle: 'En attente' }),
  Object.freeze({ id: 'epuise', libelle: 'Épuisés' }),
]);

/** Onglets de catégorie du catalogue. */
export const CATEGORIES_MENU = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous' }),
  Object.freeze({ id: 'terroir', libelle: 'Plats du Terroir' }),
  Object.freeze({ id: 'grillades', libelle: 'Grillades & Poissons' }),
  Object.freeze({ id: 'entrees', libelle: 'Entrées' }),
  Object.freeze({ id: 'accompagnements', libelle: 'Accompagnements' }),
  Object.freeze({ id: 'boissons', libelle: 'Boissons & Desserts' }),
]);

/**
 * Catalogue de démonstration. `recherche` alimente la recherche plein texte,
 * `statut` la bascule de disponibilité.
 */
const PLATS_MENU = Object.freeze([
  Object.freeze({
    id: 'ndole-royal',
    nom: 'Ndolé Royal Crevettes & Viande Fumée',
    categorie: 'terroir',
    categorieLibelle: 'Plats du Terroir',
    temps: '25 min',
    accompagnements: 'Miondo, Plantains mûrs',
    prix: 8500,
    statut: 'attente',
    image: crevettes,
    recherche:
      'ndole royal crevettes viande fumee miondo plantains murs plats du terroir',
  }),
  Object.freeze({
    id: 'poulet-dg',
    nom: 'Poulet DG Traditionnel',
    categorie: 'terroir',
    categorieLibelle: 'Plats du Terroir',
    temps: '30 min',
    accompagnements: 'Plantains mûrs, Haricots verts',
    prix: 7500,
    statut: 'actif',
    image: poulet,
    recherche: 'poulet dg traditionnel plantains murs haricots verts terroir',
  }),
  Object.freeze({
    id: 'capitaine-braise',
    nom: 'Capitaine Braisé Géant',
    categorie: 'grillades',
    categorieLibelle: 'Grillades & Poissons',
    temps: '35 min',
    accompagnements: "Bobolo, Frites d'aloco",
    prix: 12000,
    statut: 'actif',
    image: poisson,
    recherche: 'capitaine braise geant bobolo frites aloco grillades poissons',
  }),
  Object.freeze({
    id: 'taro-sauce-jaune',
    nom: 'Taro Sauce Jaune & Tripes',
    categorie: 'terroir',
    categorieLibelle: 'Plats du Terroir',
    temps: '20 min',
    accompagnements: 'Garniture complète',
    prix: 6500,
    statut: 'epuise',
    image: feuille,
    recherche: 'taro sauce jaune tripes garniture complete plats du terroir',
  }),
  Object.freeze({
    id: 'koki',
    nom: 'Koki de Haricots Rouges',
    categorie: 'entrees',
    categorieLibelle: 'Entrées & Terroir',
    temps: '15 min',
    accompagnements: 'Banane plantain vapeur',
    prix: 3500,
    statut: 'actif',
    image: feuille,
    recherche: 'koki haricots rouges banane plantain vapeur entrees terroir',
  }),
  Object.freeze({
    id: 'eru',
    nom: 'Eru aux Peaux de Bœuf & Waterleaf',
    categorie: 'terroir',
    categorieLibelle: 'Plats du Terroir',
    temps: '25 min',
    accompagnements: 'Garri, Water fufu',
    prix: 7000,
    statut: 'actif',
    image: feuille,
    recherche: 'eru peaux boeuf waterleaf garri water fufu plats du terroir',
  }),
]);

function formaterRecherche(valeur = '') {
  return valeur
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

/** Complète un plat avec ce qui doit être affiché (statut, action, état). */
function enrichirPlat(plat) {
  const statut = STATUTS_PLAT[plat.statut];

  return {
    ...plat,
    statutLibelle: statut.libelle,
    statutTon: statut.ton,
    action: ACTIONS_STATUT[plat.statut],
    epuise: plat.statut === 'epuise',
  };
}

/** Catalogue complet (copie fidèle des données figées). */
export function getPlatsMenu() {
  return PLATS_MENU.map((plat) => ({ ...plat }));
}

/** Statut suivant d'un plat, ou `null` si la transition n'existe pas. */
export function statutSuivant(statutId) {
  return ACTIONS_STATUT[statutId]?.cible ?? null;
}

/** Message de confirmation associé à une transition de statut. */
export function messageTransition(statutCible) {
  if (statutCible === 'actif') return 'validé et publié sur la carte.';
  if (statutCible === 'epuise') return 'déclaré en rupture de stock.';
  return 'mis à jour.';
}

/**
 * Plats filtrés par recherche, statut et catégorie, prêts pour l'affichage.
 */
export function getPlatsFiltres(
  plats = [],
  { recherche = '', statut = 'tous', categorie = 'tous' } = {},
) {
  const requete = formaterRecherche(recherche.trim());

  return plats
    .filter((plat) => statut === 'tous' || plat.statut === statut)
    .filter((plat) => categorie === 'tous' || plat.categorie === categorie)
    .filter(
      (plat) =>
        !requete ||
        formaterRecherche(`${plat.nom} ${plat.recherche}`).includes(requete),
    )
    .map(enrichirPlat);
}

/** Indicateurs synthétiques du catalogue. */
export function getMetriquesMenu(plats = []) {
  const total = plats.length;
  const actifs = plats.filter((plat) => plat.statut === 'actif').length;
  const enAttente = plats.filter((plat) => plat.statut === 'attente').length;
  const epuises = plats.filter((plat) => plat.statut === 'epuise').length;

  return {
    total,
    actifs,
    enAttente,
    epuises,
    pourcentageActifs: total ? Math.round((actifs / total) * 100) : 0,
  };
}
