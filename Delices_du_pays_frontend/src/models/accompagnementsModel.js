/**
 * Modèle « Gestion des Accompagnements & Suppléments » — espace Direction.
 * Aucun backend : le catalogue des garnitures, sauces et extras est simulé
 * localement, avec ses disponibilités, ses tarifs et ses filtres.
 * Aucune dépendance à React ni à l'affichage.
 */

import crevettes from '../assets/images/crevettes.jpg';
import feuille from '../assets/images/feuille.jpg';
import poisson from '../assets/images/poisson.jpg';
import poulet from '../assets/images/poulet.jpg';
import jus from '../assets/images/jus.jpg';
import { formatPrix } from './platModel';

/** Catégories de garnitures (filtres + formulaire de création). */
export const CATEGORIES_ACCOMPAGNEMENTS = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous' }),
  Object.freeze({ id: 'feculents', libelle: 'Féculents du Terroir' }),
  Object.freeze({ id: 'fritures', libelle: 'Fritures & Plantains' }),
  Object.freeze({ id: 'legumes', libelle: 'Légumes & Sauces' }),
  Object.freeze({ id: 'speciaux', libelle: 'Suppléments Spéciaux' }),
]);

/** Filtres de tarification. */
export const FILTRES_PRIX = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous prix' }),
  Object.freeze({ id: 'inclus', libelle: 'Inclus (0F)' }),
  Object.freeze({ id: 'payants', libelle: 'Payants (+F)' }),
]);

/** Filtres de disponibilité. */
export const FILTRES_STOCK = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous' }),
  Object.freeze({ id: 'stock', libelle: 'En stock' }),
  Object.freeze({ id: 'rupture', libelle: 'Rupture' }),
]);

/** Catégories proposées au formulaire de création rapide. */
export const CATEGORIES_CREATION = Object.freeze(
  CATEGORIES_ACCOMPAGNEMENTS.filter((categorie) => categorie.id !== 'tous'),
);

/** Plats auxquels un accompagnement peut être rattaché (puces du formulaire). */
export const PLATS_COMPATIBLES = Object.freeze([
  'Ndolé Royal',
  'Poulet DG',
  'Grillades Braisées',
  'Koki Traditionnel',
  'Tous les Plats',
]);

/**
 * Catalogue de démonstration. `prix` vaut 0 pour une garniture incluse,
 * `supplement` porte le montant de la portion supplémentaire, `recherche`
 * alimente la recherche plein texte.
 */
const ACCOMPAGNEMENTS = Object.freeze([
  Object.freeze({
    id: 'miondo-artisanal',
    nom: 'Miondo artisanal',
    sousTitre: 'Bâtonnets de manioc fin',
    categorie: 'feculents',
    badge: 'Terroir',
    description:
      'Ficelé à la main, cuisson vapeur douce. Ingrédient signature du littoral.',
    prix: 0,
    supplement: 1000,
    note: 'INCLUS AVEC PLAT',
    platsAssocies: ['Ndolé Royal', 'Poisson Braisé Kribi'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: feuille,
    recherche:
      'miondo artisanal manioc vapeur feculents terroir ndole poisson braise',
  }),
  Object.freeze({
    id: 'bobolo-traditionnel',
    nom: 'Bobolo traditionnel',
    sousTitre: 'Manioc fermenté généreux',
    categorie: 'feculents',
    badge: 'Terroir',
    description:
      'Bâton épais et fondant, fermentation artisanale équilibrée.',
    prix: 0,
    supplement: 1000,
    note: 'INCLUS AVEC PLAT',
    platsAssocies: ['Capitaine Braisé', 'Koki du Village'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: feuille,
    recherche:
      'bobolo traditionnel manioc fermente feculents terroir capitaine koki',
  }),
  Object.freeze({
    id: 'plantains-murs-vapeur',
    nom: 'Plantains mûrs vapeur',
    sousTitre: 'Plantains doux de Njombé',
    categorie: 'fritures',
    badge: 'Vapeur',
    description:
      'Plantains doux de Njombé cuits à la vapeur, tendres et parfumés.',
    prix: 0,
    supplement: 1200,
    note: 'INCLUS AVEC PLAT',
    platsAssocies: ['Poulet DG', 'Ndolé Gambas'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: jus,
    recherche:
      'plantains murs vapeur njombe fritures plantain poulet dg ndole gambas',
  }),
  Object.freeze({
    id: 'frites-aloco',
    nom: "Frites d'aloco dorées",
    sousTitre: 'Plantains frits caramélisés',
    categorie: 'fritures',
    badge: 'Fritures',
    description:
      'Dorure croustillante à l’huile végétale pure, cœur moelleux et sucré.',
    prix: 1500,
    note: 'EXTRA PAYANT',
    platsAssocies: ['Grillades Mixtes', 'Brochettes de Filet'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: poulet,
    recherche:
      'frites aloco dorees plantains frits fritures grillades brochettes filet',
  }),
  Object.freeze({
    id: 'frites-igname',
    nom: "Frites d'igname croustillantes",
    sousTitre: 'Igname blanche de l’Ouest',
    categorie: 'fritures',
    badge: 'Nouveau',
    nouveau: true,
    description:
      "Igname blanche de l'Ouest du Cameroun, taillée en bâtonnets épais.",
    prix: 1500,
    note: 'EXTRA PAYANT',
    platsAssocies: ['Poissons Braisés', 'Grillades de Bœuf'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: feuille,
    recherche:
      'frites igname croustillantes ouest fritures poissons braises boeuf',
  }),
  Object.freeze({
    id: 'taro-pile',
    nom: 'Taro pilé traditionnel',
    sousTitre: null,
    categorie: 'feculents',
    badge: 'Terroir',
    description:
      'Pilé au mortier en bois. Arrivage attendu pour le service du soir (19h00).',
    prix: 0,
    note: null,
    platsAssocies: ['Taro Sauce Jaune Achu'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'epuise',
    image: feuille,
    recherche: 'taro pile traditionnel feculents terroir achu sauce jaune',
  }),
  Object.freeze({
    id: 'sauce-pimentee',
    nom: 'Sauce Pimentée Délices du Pays',
    sousTitre: 'Maison',
    categorie: 'legumes',
    badge: 'Sauces',
    description:
      'Piment habanero, ail sauvage du pays et huile infusée au gingembre.',
    prix: 0,
    note: 'OFFERT SUR DEMANDE',
    platsAssocies: ['Toute la carte'],
    labelPlats: 'COMPATIBLE',
    statut: 'disponible',
    image: crevettes,
    recherche:
      'sauce pimentee delices du pays maison piment habanero ail legumes',
  }),
  Object.freeze({
    id: 'sauce-braise-njansan',
    nom: 'Sauce braise aux épices de Njansan',
    sousTitre: null,
    categorie: 'speciaux',
    badge: 'Signature',
    signature: true,
    description:
      'Réduction lente au Njansan rôti, rondelles et poivre blanc de Penja.',
    prix: 800,
    note: 'SUPPLÉMENT GOURMET',
    platsAssocies: ['Poissons Braisés', 'Côtes de Porc'],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: 'disponible',
    image: poisson,
    recherche:
      'sauce braise epices njansan signature speciaux poissons cotes porc',
  }),
]);

/** Actions proposées selon la disponibilité (libellé, icône, ton). */
const ACTIONS_STATUT = Object.freeze({
  disponible: Object.freeze({
    libelle: 'Mettre en rupture',
    icone: 'block',
    ton: 'danger',
  }),
  epuise: Object.freeze({
    libelle: 'Réactiver en stock',
    icone: 'restart_alt',
    ton: 'sage',
  }),
});

function formaterRecherche(valeur = '') {
  return valeur
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

/** Complète un accompagnement avec ce qui doit être affiché. */
function enrichirAccompagnement(item) {
  const epuise = item.statut === 'epuise';
  const inclus = item.prix === 0;

  return {
    ...item,
    epuise,
    inclus,
    statutLibelle: epuise ? 'ÉPUISÉ CE MIDI' : 'DISPONIBLE',
    statutTon: epuise ? 'crimson' : 'sage',
    prixAffiche: inclus ? '0' : `+${formatPrix(item.prix)}`,
    prixTon: inclus ? 'inclus' : 'payant',
    action: ACTIONS_STATUT[item.statut],
  };
}

/** Catalogue complet (copie fidèle des données figées). */
export function getAccompagnements() {
  return ACCOMPAGNEMENTS.map((item) => ({ ...item }));
}

/**
 * Accompagnements filtrés par recherche, catégorie, tarification et
 * disponibilité, prêts pour l'affichage.
 */
export function getAccompagnementsFiltres(
  items = [],
  { recherche = '', categorie = 'tous', prix = 'tous', stock = 'tous' } = {},
) {
  const requete = formaterRecherche(recherche.trim());

  return items
    .filter((item) => categorie === 'tous' || item.categorie === categorie)
    .filter((item) => prix === 'tous' || (item.prix === 0) === (prix === 'inclus'))
    .filter(
      (item) =>
        stock === 'tous' ||
        (item.statut === 'epuise') === (stock === 'rupture'),
    )
    .filter(
      (item) =>
        !requete ||
        formaterRecherche(`${item.nom} ${item.recherche}`).includes(requete),
    )
    .map(enrichirAccompagnement);
}

/** Indicateurs synthétiques du catalogue. */
export function getMetriquesAccompagnements(items = []) {
  const total = items.length;
  const inclus = items.filter((item) => item.prix === 0).length;
  const payants = items.filter((item) => item.prix > 0).length;
  const epuises = items.filter((item) => item.statut === 'epuise').length;

  return { total, inclus, payants, epuises };
}

/** Message de confirmation associé à une bascule de disponibilité. */
export function messageDisponibilite(statutCible) {
  return statutCible === 'epuise'
    ? 'déclaré en rupture de stock.'
    : 'réactivé en stock.';
}

/** Fabrique une fiche d'accompagnement à partir du formulaire de création. */
export function creerAccompagnement(champs = {}) {
  const nom = (champs.nom ?? '').trim();
  const categorie = CATEGORIES_CREATION.find(
    (element) => element.id === champs.categorie,
  );
  const prix = champs.mode === 'payant' ? Number(champs.montant) || 0 : 0;

  return {
    id: `acc-${Date.now()}`,
    nom,
    sousTitre: null,
    categorie: champs.categorie,
    badge: categorie ? categorie.libelle.split(' ')[0] : 'Nouveau',
    description: 'Nouvelle fiche créée depuis le poste Direction.',
    prix,
    note: prix === 0 ? 'INCLUS AVEC PLAT' : 'EXTRA PAYANT',
    platsAssocies: champs.plats ?? [],
    labelPlats: 'PLATS ASSOCIÉS',
    statut: champs.disponible ? 'disponible' : 'epuise',
    image: feuille,
    recherche: nom,
  };
}
