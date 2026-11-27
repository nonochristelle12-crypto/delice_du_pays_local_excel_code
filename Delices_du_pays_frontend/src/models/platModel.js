import crevettes from '../assets/images/crevettes.jpg';
import feuille from '../assets/images/feuille.jpg';
import jus from '../assets/images/jus.jpg';
import poisson from '../assets/images/poisson.jpg';
import poulet from '../assets/images/poulet.jpg';

/**
 * Données de la carte — aucune logique d'affichage.
 * Les prix sont exprimés en FCFA et alignés sur le prototype interactif.
 */
export const PLATS = Object.freeze([
  {
    id: 'ndole',
    nom: 'Ndolé Royal & Plantains Mûrs',
    prix: 14500,
    description:
      'Feuilles de ndolé fraîches du Littoral, arachides douces, crevettes tigrées sautées et tranches de plantain doré.',
    descriptionLongue:
      "Véritable joyau culinaire des peuples Sawa du Wouri, notre Ndolé Royal réinvente l'emblème national. De tendres jeunes feuilles de Vernonia sont mijotées dans une crème d'arachides dorées du Nord et sublimées par des gambas géantes.",
    region: 'Littoral, Cameroun',
    ingredients: [
      'Gambas tigrées géantes',
      'Feuilles de Ndolé sélectionnées',
      "Pâte d'arachides blondes",
      'Écrevisses fumées de Manoka',
      'Ail & épices secrètes du Littoral',
    ],
    allergenes: 'Crustacés, Arachides. Sans gluten.',
    categorie: 'poissons',
    type: 'plat',
    badge: 'Plat National',
    badgeVariante: 'sombre',
    badgeMenu: 'Signature',
    badgeMenuVariante: 'or',
    note: 'Recette de grand-mère',
    noteVariante: 'or',
    temps: '20 min',
    image: crevettes,
    signature: true,
  },
  {
    id: 'bar',
    nom: 'Bar Braisé & Bâtons de Manioc',
    prix: 16000,
    description:
      "Bar entier de l'océan Atlantique rôti au bois de mangrove, épices sauvages de Manjo (djansan, rondelle) et bobolo tiède.",
    descriptionLongue:
      "Bar entier de l'océan Atlantique rôti au bois de mangrove, épices sauvages de Manjo (djansan, rondelle) et bobolo tiède avec piment écrasé maison.",
    region: 'Wouri, Cameroun',
    ingredients: [
      "Bar entier de l'Atlantique",
      'Épices sauvages de Manjo',
      'Bobolo tiède',
      'Piment écrasé maison',
      'Huile de palme rouge',
    ],
    allergenes: 'Poissons. Sans gluten.',
    categorie: 'poissons',
    type: 'plat',
    badge: 'Spécialité Braise',
    badgeVariante: 'ambre',
    badgeMenu: 'Frais du jour',
    badgeMenuVariante: 'sage',
    note: 'Fumé minute',
    noteVariante: 'ambre',
    temps: '20 min',
    image: poisson,
    signature: true,
  },
  {
    id: 'dg',
    nom: 'Poulet DG Festif',
    prix: 13000,
    description:
      'Poulet fermier confit et rissolé, rondelles de plantain caramélisées, poivrons multicolores et sauce veloutée.',
    descriptionLongue:
      'Recette historique des directeurs généraux, associant morceaux choisis de volaille dorée, alloco croustillant et réduction aromatisée aux légumes frais des hauts plateaux.',
    region: 'Hauts Plateaux, Cameroun',
    ingredients: [
      'Poulet fermier doré',
      'Plantain mûr caramélisé',
      'Poivrons multicolores',
      'Carottes & haricots verts',
      'Sauce veloutée maison',
    ],
    allergenes: 'Aucun allergène majeur. Sans gluten.',
    categorie: 'viandes',
    type: 'plat',
    badge: 'Coup de Cœur',
    badgeVariante: 'ambre',
    badgeMenu: 'Coup de Cœur',
    badgeMenuVariante: 'ambre',
    note: 'Façon chef',
    noteVariante: 'or',
    temps: '25 min',
    image: poulet,
    signature: false,
  },
  {
    id: 'koki',
    nom: 'Koki Onctueux du Noun',
    prix: 9500,
    description:
      "Pâte de cornille aérée à la vapeur en papillote de bananier, filet d'huile rouge parfumée, racine de manioc douce.",
    descriptionLongue:
      "Grand classique de l'Ouest camerounais, cuit lentement à la vapeur douce avec huile de palme naturelle chauffée pour une texture aérienne fondante.",
    region: 'Noun, Cameroun',
    ingredients: [
      'Pâte de cornille aérée',
      'Huile rouge parfumée',
      'Feuilles de bananier',
      'Racine de manioc douce',
      'Épices du terroir',
    ],
    allergenes: 'Aucun allergène majeur. Sans gluten.',
    categorie: 'terroir',
    type: 'plat',
    badge: 'Terroir',
    badgeVariante: 'sombre',
    badgeMenu: 'Terroir',
    badgeMenuVariante: 'terroir',
    note: 'Vapeur douce',
    noteVariante: 'or',
    temps: '15 min',
    image: feuille,
    signature: false,
  },
  {
    id: 'folere',
    nom: 'Jus de Foléré Prestige',
    prix: 4000,
    description:
      "Calices d'hibiscus du Nord, menthe sauvage et pointe de gingembre.",
    descriptionLongue:
      "Boisson royale rafraîchissante préparée selon la méthode traditionnelle du Grand Nord, mariant la vivacité de l'hibiscus aux arômes bienfaisants des menthes locales.",
    region: 'Grand Nord, Cameroun',
    ingredients: [
      "Calices d'hibiscus",
      'Menthe sauvage',
      'Gingembre frais',
      'Sucre de canne léger',
    ],
    allergenes: 'Aucun allergène majeur.',
    categorie: 'boissons',
    type: 'boisson',
    badge: 'Breuvage Rare',
    badgeVariante: 'sombre',
    badgeMenu: 'Breuvage Rare',
    badgeMenuVariante: 'crimson',
    surTitre: 'Fraîcheur Terroir',
    note: 'Infusé à froid',
    noteVariante: 'or',
    temps: '5 min',
    image: jus,
    signature: true,
  },
]);

/**
 * Catalogue courant. Il démarre avec la carte de démonstration puis peut être
 * remplacé par la carte réelle de l'API (`menuModel.chargerMenu`).
 */
let catalogue = PLATS;

/** Garnitures proposées avec les plats chauds — une seule est incluse. */
export const ACCOMPAGNEMENTS = Object.freeze([
  {
    id: 'plantain',
    libelle: 'Plantain mûr vapeur',
    description: 'Fondant et naturellement caramélisé',
    recommande: true,
  },
  {
    id: 'miondo',
    libelle: 'Miondo traditionnel',
    description: 'Fins bâtonnets de manioc fermenté en feuilles',
  },
  {
    id: 'riz',
    libelle: 'Riz blanc parfumé du terroir',
    description: 'Grain long, vapeur parfumée à la citronnelle',
  },
  {
    id: 'bobolo',
    libelle: 'Bobolo artisanal',
    description: 'Gros bâton de manioc roulé authentique',
  },
]);

export const ACCOMPAGNEMENT_PAR_DEFAUT = 'plantain';

/** Niveaux de piment proposés sur la fiche plat. */
export const NIVEAUX_PIMENT = Object.freeze([
  {
    id: 'doux',
    libelle: 'Doux',
    description: 'Parfumé seul',
    icone: 'eco',
  },
  {
    id: 'moyen',
    libelle: 'Moyen',
    description: 'Équilibré',
    icone: 'local_fire_department',
  },
  {
    id: 'a_part',
    libelle: 'À part',
    description: 'En saucier',
    icone: 'ramen_dining',
  },
]);

export const PIMENT_PAR_DEFAUT = 'moyen';

export function getAccompagnementById(id) {
  return ACCOMPAGNEMENTS.find((option) => option.id === id) ?? null;
}

export function getPimentById(id) {
  return NIVEAUX_PIMENT.find((niveau) => niveau.id === id) ?? null;
}

/** Spécialités mises en avant sur l'accueil (catalogue courant). */
export function getPlatsSignature() {
  return catalogue.filter((plat) => plat.signature);
}

/** Compatibilité : instantané de la carte de démonstration. */
export const PLATS_SIGNATURE = Object.freeze(
  PLATS.filter((plat) => plat.signature),
);

export function getPlatById(id) {
  return catalogue.find((plat) => plat.id === id) ?? null;
}

export function getCatalogue() {
  return catalogue;
}

/**
 * Remplace le catalogue affiché (carte réelle). Les groupes de navigation
 * sont reconstruits à partir des catégories du backend.
 */
export function remplacerCatalogue(nouveauxPlats, nouveauxGroupes = null) {
  if (!Array.isArray(nouveauxPlats) || nouveauxPlats.length === 0) {
    return false;
  }

  catalogue = nouveauxPlats;

  if (Array.isArray(nouveauxGroupes) && nouveauxGroupes.length > 0) {
    groupesMenu = nouveauxGroupes;
  }

  return true;
}

/** Revient à la carte de démonstration (tests, API indisponible…). */
export function reinitialiserCatalogue() {
  catalogue = PLATS;
  groupesMenu = GROUPES_MENU;
}

/** Formate 14500 en « 14 500 ». Le suffixe FCFA reste à la charge de la vue. */
export function formatPrix(prix) {
  return String(prix).replace(/\B(?=(\d{3})+(?!\d))/g, ' ');
}

/**
 * Groupes de la carte et puces de sous-catégorie.
 * « tous » affiche l'intégralité du groupe.
 */
export const GROUPES_MENU = Object.freeze([
  {
    id: 'plats',
    libelle: 'Plats Chauds & Mets',
    categories: [
      { id: 'tous', libelle: 'Tous les mets' },
      { id: 'poissons', libelle: 'Poissons & Crustacés' },
      { id: 'viandes', libelle: 'Volailles & Viandes' },
      { id: 'terroir', libelle: 'Traditions du Terroir' },
      { id: 'accompagnements', libelle: 'Accompagnements' },
    ],
  },
  {
    id: 'boissons',
    libelle: 'Boissons & Nectars',
    categories: [
      { id: 'tous', libelle: 'Tous les breuvages' },
      { id: 'boissons', libelle: 'Jus & Infusions' },
    ],
  },
]);

/** Groupes affichés : carte de démonstration, puis catégories de l'API. */
let groupesMenu = GROUPES_MENU;

export function getGroupesMenu() {
  return groupesMenu;
}

export function getGroupeMenu(id) {
  return groupesMenu.find((groupe) => groupe.id === id) ?? groupesMenu[0];
}

/** Plats d'un groupe (« plats » ou « boissons »), filtrés par sous-catégorie. */
export function filtrerPlats(groupeId, categorieId = 'tous') {
  const groupe = getGroupeMenu(groupeId);
  if (!groupe) return [];

  const estBoisson = groupe.id === 'boissons';

  return catalogue.filter((plat) => {
    const dansGroupe = estBoisson
      ? plat.type === 'boisson'
      : plat.type !== 'boisson';

    if (!dansGroupe) return false;
    return categorieId === 'tous' || plat.categorie === categorieId;
  });
}
