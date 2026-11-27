/**
 * Modèle « service » — données simulées du service en salle.
 * Aucun backend : le plan de salle, les appels, les commandes et les
 * encaissements sont locaux. Les tables référencées viennent de `tableModel`
 * et les visuels des plats de `platModel` pour rester cohérents.
 */

import { getPlatById } from './platModel';
import { getTableByNumero } from './tableModel';

export const ONGLETS_SERVICE = Object.freeze([
  Object.freeze({
    id: 'plan',
    libelle: 'Plan de salle',
    icone: 'table_restaurant',
    titre: 'Plan de salle',
    description: 'Vue d’ensemble du service et des priorités de salle.',
  }),
  Object.freeze({
    id: 'commandes',
    libelle: 'Commandes',
    icone: 'receipt_long',
    titre: 'Commandes',
    description: 'Validez les commandes et transmettez-les à la cuisine.',
  }),
  Object.freeze({
    id: 'encaissements',
    libelle: 'Encaissements',
    icone: 'point_of_sale',
    titre: 'Encaissements',
    description: 'Encaissez les tables et libérez la salle.',
  }),
]);

export const STATUTS_SERVICE = Object.freeze({
  A_VERIFIER: 'a_verifier',
  EN_CUISINE: 'en_cuisine',
  A_ENCAISSER: 'a_encaisser',
  SEREIN: 'serein',
});

/**
 * Priorités immédiates affichées sur le plan de salle.
 * Les montants et les détails sont des données de démonstration.
 */
const PRIORITES_SERVICE = Object.freeze([
  Object.freeze({
    numero: '08',
    convives: 4,
    total: 31500,
    statut: STATUTS_SERVICE.A_VERIFIER,
    badge: 'Prête en passe',
    detail: '1 Ndolé Royal, 1 Poulet DG, 1 Foléré',
    icone: 'restaurant',
    action: 'Vérifier',
  }),
  Object.freeze({
    numero: '04',
    convives: 2,
    total: 20000,
    statut: STATUTS_SERVICE.A_VERIFIER,
    badge: 'Nouvelle commande',
    detail: '1 Bar Braisé, 1 Foléré',
    icone: 'restaurant',
    action: 'Vérifier',
  }),
  Object.freeze({
    numero: '12',
    convives: 2,
    total: 48000,
    statut: STATUTS_SERVICE.A_ENCAISSER,
    badge: 'Note demandée',
    detail: 'Règlement direct Mobile / Carte',
    icone: 'credit_card',
    action: 'Encaisser',
  }),
  Object.freeze({
    numero: '02',
    convives: 3,
    total: 22500,
    statut: STATUTS_SERVICE.A_ENCAISSER,
    badge: 'Note demandée',
    detail: 'Règlement direct Mobile / Carte',
    icone: 'credit_card',
    action: 'Encaisser',
  }),
]);

/**
 * Appels du service, du plus ancien au plus récent.
 * `minutes` sert au tri et au code couleur, `temps` à l'affichage.
 */
const APPELS_SERVICE = Object.freeze([
  Object.freeze({
    id: 'appel-04',
    numero: '04',
    titre: 'Appel serveur',
    message: "Demande d'eau & condiments",
    minutes: 4,
    temps: '4 min',
    urgence: 'urgent',
  }),
  Object.freeze({
    id: 'appel-12',
    numero: '12',
    titre: 'Appel serveur',
    message: "Demande de carafe d'eau fraîche",
    minutes: 2,
    temps: '2 min',
    urgence: 'modere',
  }),
  Object.freeze({
    id: 'appel-02',
    numero: '02',
    titre: 'Appel serveur',
    message: 'Demande de desserts',
    minutes: 0,
    temps: '< 1 min',
    urgence: 'recent',
  }),
]);

/**
 * Commandes du service.
 * - Tables 08 et 04 : commandes à vérifier avant transmission en cuisine.
 * - Tables 12 et 02 : commandes servies, additions à encaisser.
 */
const COMMANDES_SERVICE = Object.freeze([
  Object.freeze({
    id: 'CMD-0842',
    numero: '08',
    convives: 4,
    arrivee: 'il y a 8 min',
    transmiseA: '19:42',
    note: 'Piment bien dosé svp',
    statut: 'a_valider',
    articles: Object.freeze([
      Object.freeze({
        id: 'ndole',
        platId: 'ndole',
        nom: 'Ndolé Royal Crevettes',
        quantite: 1,
        prix: 14500,
        detail: 'Accompagnement : Plantain mûr',
        remplacement: null,
      }),
      Object.freeze({
        id: 'dg',
        platId: 'dg',
        nom: 'Poulet DG Festif',
        quantite: 1,
        prix: 13000,
        detail: 'Piment séparé • Cuisson dorée',
        remplacement: null,
      }),
      Object.freeze({
        id: 'folere',
        platId: 'folere',
        nom: 'Jus de Foléré Prestige',
        quantite: 1,
        prix: 4000,
        detail: "Infusion d'hibiscus frais, menthe & clou de girofle",
        remplacement: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'CMD-0843',
    numero: '08',
    convives: 4,
    arrivee: 'il y a 6 min',
    transmiseA: '19:44',
    note: 'Sans piment, merci',
    statut: 'a_valider',
    articles: Object.freeze([
      Object.freeze({
        id: 'bar',
        platId: 'bar',
        nom: 'Bar Braisé & Bâtons de Manioc',
        quantite: 1,
        prix: 16000,
        detail: 'Braise au bois de mangrove',
        remplacement: null,
      }),
      Object.freeze({
        id: 'folere',
        platId: 'folere',
        nom: 'Jus de Foléré Prestige',
        quantite: 1,
        prix: 4000,
        detail: "Infusion d'hibiscus frais, menthe & clou de girofle",
        remplacement: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'CMD-0847',
    numero: '04',
    convives: 2,
    arrivee: 'il y a 3 min',
    transmiseA: '19:47',
    note: 'Sans piment, merci',
    statut: 'a_valider',
    articles: Object.freeze([
      Object.freeze({
        id: 'bar',
        platId: 'bar',
        nom: 'Bar Braisé & Bâtons de Manioc',
        quantite: 1,
        prix: 16000,
        detail: 'Braise au bois de mangrove',
        remplacement: null,
      }),
      Object.freeze({
        id: 'folere',
        platId: 'folere',
        nom: 'Jus de Foléré Prestige',
        quantite: 1,
        prix: 4000,
        detail: "Infusion d'hibiscus frais, menthe & clou de girofle",
        remplacement: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'CMD-0817',
    numero: '12',
    convives: 2,
    arrivee: 'il y a 42 min',
    transmiseA: '18:55',
    note: '',
    statut: 'servie',
    articles: Object.freeze([
      Object.freeze({
        id: 'bar',
        platId: 'bar',
        nom: 'Bar Braisé & Bâtons de Manioc',
        quantite: 2,
        prix: 16000,
        detail: 'Braise au bois de mangrove',
        remplacement: null,
      }),
      Object.freeze({
        id: 'folere',
        platId: 'folere',
        nom: 'Jus de Foléré Prestige',
        quantite: 4,
        prix: 4000,
        detail: "Infusion d'hibiscus frais, menthe & clou de girofle",
        remplacement: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'CMD-0839',
    numero: '02',
    convives: 3,
    arrivee: 'il y a 55 min',
    transmiseA: '18:40',
    note: '',
    statut: 'servie',
    articles: Object.freeze([
      Object.freeze({
        id: 'koki',
        platId: 'koki',
        nom: 'Koki Onctueux du Noun',
        quantite: 1,
        prix: 9500,
        detail: 'Papillote de bananier • Manioc doux',
        remplacement: null,
      }),
      Object.freeze({
        id: 'dg',
        platId: 'dg',
        nom: 'Poulet DG Festif',
        quantite: 1,
        prix: 13000,
        detail: 'Piment séparé • Cuisson dorée',
        remplacement: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'CMD-0818',
    numero: '12',
    convives: 2,
    arrivee: 'il y a 38 min',
    transmiseA: '18:50',
    note: 'Addition séparée',
    statut: 'servie',
    articles: Object.freeze([
      Object.freeze({
        id: 'ndole',
        platId: 'ndole',
        nom: 'Ndolé Royal Crevettes',
        quantite: 1,
        prix: 14500,
        detail: 'Accompagnement : Plantain mûr',
        remplacement: null,
      }),
      Object.freeze({
        id: 'folere',
        platId: 'folere',
        nom: 'Jus de Foléré Prestige',
        quantite: 1,
        prix: 4000,
        detail: "Infusion d'hibiscus frais, menthe & clou de girofle",
        remplacement: null,
      }),
    ]),
  }),
]);

/**
 * Additions à encaisser, une par addition (même sur une même table).
 * Chaque encaissement référence les commandes qu'il couvre.
 */
export const ENCAISSEMENTS_SERVICE = Object.freeze([
  Object.freeze({
    id: 'ADD-0817',
    numero: '12',
    convives: 2,
    total: 48000,
    statut: 'a_encaisser',
    detail: 'Note Table 12 — Banquette Royale',
    commandes: ['CMD-0817'],
  }),
  Object.freeze({
    id: 'ADD-0818',
    numero: '12',
    convives: 2,
    total: 20000,
    statut: 'a_encaisser',
    detail: 'Note Table 12 — Addition supplémentaire',
    commandes: ['CMD-0818'],
  }),
  Object.freeze({
    id: 'ADD-0839',
    numero: '02',
    convives: 3,
    total: 22500,
    statut: 'a_encaisser',
    detail: 'Note Table 02 — Terrasse',
    commandes: ['CMD-0839'],
  }),
]);

/** Motifs proposés lors du refus d'une commande. */
export const MOTIFS_REFUS = Object.freeze([
  Object.freeze({
    id: 'rupture',
    libelle: 'Rupture en cuisine',
    details: 'Rupture de miondo frais en cuisine pour cette table.',
  }),
  Object.freeze({
    id: 'client_absent',
    libelle: 'Convives absents',
    details: 'La table est inoccupée lors du passage serveur.',
  }),
  Object.freeze({
    id: 'erreur',
    libelle: 'Erreur de commande',
    details: 'La commande ne correspond pas à la demande des convives.',
  }),
]);

/** Moyens de règlement proposés au comptoir. */
export const MOYENS_PAIEMENT = Object.freeze([
  Object.freeze({
    id: 'especes',
    libelle: 'Espèces',
    sousTitre: 'Cash standard',
    icone: 'payments',
  }),
  Object.freeze({
    id: 'om',
    libelle: 'Orange Money',
    sousTitre: 'Code marchand',
    icone: 'phonelink_ring',
  }),
  Object.freeze({
    id: 'momo',
    libelle: 'MTN MoMo',
    sousTitre: 'Paiement direct',
    icone: 'qr_code_scanner',
  }),
  Object.freeze({
    id: 'cb',
    libelle: 'Carte Bancaire',
    sousTitre: 'TPE sans contact',
    icone: 'credit_card',
  }),
]);

/**
 * Synthèse du service. Les valeurs de base sont fixes pour la démonstration ;
 * les compteurs « en cuisine » et « à encaisser » suivent les priorités.
 */
const SYNTHESE_BASE = Object.freeze({
  actives: 6,
  enCuisine: 2,
});

export const CITATION_SERVICE =
  '« Le raffinement réside dans la précision du geste discret. »';

export function calculerTotalCommande(articles = []) {
  return articles.reduce(
    (total, article) => total + article.prix * article.quantite,
    0,
  );
}

export function compterArticlesCommande(articles = []) {
  return articles.reduce((total, article) => total + article.quantite, 0);
}

export function getPrioritesService() {
  return PRIORITES_SERVICE.map((priorite) => {
    const table = getTableByNumero(priorite.numero);

    return {
      ...priorite,
      nom: table?.nom ?? 'Table',
      serveur: table?.serveur ?? '',
    };
  });
}

export function getAppelsService() {
  return APPELS_SERVICE.map((appel) => {
    const table = getTableByNumero(appel.numero);

    return {
      ...appel,
      nom: table?.nom ?? 'Table',
      serveur: table?.serveur ?? '',
    };
  });
}

/**
 * Convertit un appel renvoyé par l'API (`ServerCallResponse`) au format
 * attendu par `AppelsView`. Le backend fournit `tableNumber` ; `minutes` et
 * `urgence` sont recalculés à partir de `calledAt` pour que le fil reste
 * juste entre deux rafraîchissements.
 */
export function adapterAppelApi(appel, maintenant = Date.now()) {
  const numero =
    appel?.tableNumber == null
      ? ''
      : String(appel.tableNumber).padStart(2, '0');
  const table = numero ? getTableByNumero(numero) : null;
  const appeleLe = Date.parse(appel?.calledAt ?? '');
  const minutes = Number.isFinite(appeleLe)
    ? Math.max(0, Math.floor((maintenant - appeleLe) / 60000))
    : 0;

  return {
    id: String(appel?.id ?? ''),
    numero,
    titre: 'Appel serveur',
    message: 'Le client demande un serveur',
    minutes,
    temps: formaterTempsAppel(minutes),
    urgence: minutes >= 4 ? 'urgent' : minutes >= 2 ? 'modere' : 'recent',
    nom: table?.nom ?? 'Table',
    serveur: table?.serveur ?? '',
  };
}

function formaterTempsAppel(minutes) {
  if (minutes < 1) return '< 1 min';
  if (minutes < 60) return `${minutes} min`;

  const heures = Math.floor(minutes / 60);
  if (heures < 24) return `${heures} h`;

  return `${Math.floor(heures / 24)} j`;
}

export function getCommandeService(numero = '08') {
  const commande = COMMANDES_SERVICE.find(
    (element) => element.numero === numero,
  );
  if (!commande) return null;

  const table = getTableByNumero(numero);
  const articles = commande.articles.map((article) => ({
    ...article,
    image: getPlatById(article.platId)?.image ?? null,
  }));

  return {
    ...commande,
    table,
    articles,
    total: calculerTotalCommande(articles),
    nbArticles: compterArticlesCommande(articles),
  };
}

export function getCommandeById(id) {
  const commande = COMMANDES_SERVICE.find((element) => element.id === id);
  if (!commande) return null;

  const table = getTableByNumero(commande.numero);
  const articles = commande.articles.map((article) => ({
    ...article,
    image: getPlatById(article.platId)?.image ?? null,
  }));

  return {
    ...commande,
    table,
    articles,
    total: calculerTotalCommande(articles),
    nbArticles: compterArticlesCommande(articles),
  };
}

export function getCommandesService() {
  return COMMANDES_SERVICE.map((commande) => {
    const table = getTableByNumero(commande.numero);
    const articles = commande.articles.map((article) => ({
      ...article,
      image: getPlatById(article.platId)?.image ?? null,
    }));

    return {
      ...commande,
      table,
      articles,
      total: calculerTotalCommande(articles),
      nbArticles: compterArticlesCommande(articles),
    };
  });
}

export function getEncaissementService(
  id,
  encaissements = ENCAISSEMENTS_SERVICE,
) {
  if (!id) return null;

  const encaissement = encaissements.find((element) => element.id === id);
  if (!encaissement) return null;

  const table = getTableByNumero(encaissement.numero);

  return {
    id,
    numero: encaissement.numero,
    nom: table?.nom ?? 'Table',
    convives: encaissement.convives,
    total: encaissement.total,
    note: `#2026-${encaissement.numero}`,
    statut: encaissement.statut,
    detail: encaissement.detail,
    commandes: encaissement.commandes,
  };
}

export function getEncaissementsService(
  encaissements = ENCAISSEMENTS_SERVICE,
) {
  return encaissements
    .filter((encaissement) => encaissement.statut === 'a_encaisser')
    .map((encaissement) =>
      getEncaissementService(encaissement.id, encaissements),
    )
    .filter(Boolean);
}

export function getTableEncaissementParDefaut(
  encaissements = ENCAISSEMENTS_SERVICE,
) {
  return (
    encaissements.find(
      (encaissement) => encaissement.statut === 'a_encaisser',
    )?.numero ?? null
  );
}

/**
 * Montants de coupure proposés au serveur pour le rendu de monnaie :
 * le montant exact, puis les arrondis supérieurs utiles.
 */
export function getMontantsRapides(total) {
  if (!total) return [];

  const arrondi5 = Math.ceil(total / 5000) * 5000;
  const arrondi10 = Math.ceil(total / 10000) * 10000;
  const valeurs = [...new Set([total, arrondi5, arrondi10, arrondi10 + 10000])];

  return valeurs.slice(0, 4);
}

export function getMotifRefusById(id) {
  return MOTIFS_REFUS.find((motif) => motif.id === id) ?? null;
}

export function getSyntheseService(
  appels = [],
  priorites = PRIORITES_SERVICE,
) {
  const enCuisineSupplement = priorites.filter(
    (priorite) => priorite.statut === STATUTS_SERVICE.EN_CUISINE,
  ).length;

  return {
    actives: SYNTHESE_BASE.actives,
    enCuisine: SYNTHESE_BASE.enCuisine + enCuisineSupplement,
    aEncaisser: priorites.filter(
      (priorite) => priorite.statut === STATUTS_SERVICE.A_ENCAISSER,
    ).length,
    appels: appels.length,
  };
}
