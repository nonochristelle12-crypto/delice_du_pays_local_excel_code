/**
 * Modèle « KDS » — Kitchen Display System de l'espace cuisine.
 * Aucun backend : les tickets de la brigade sont simulés localement.
 * Chaque ticket est rattaché à une colonne du flux (à lancer, en
 * préparation, prêt au passe) et porte ses articles, ses badges d'alerte
 * et son minuteur. Aucune dépendance à React ni à l'affichage.
 */

/** Colonnes du flux cuisine, de gauche à droite. */
export const COLONNES_KDS = Object.freeze([
  Object.freeze({
    id: 'a_lancer',
    titre: 'À lancer',
    couleur: 'pending',
    accroche: "Tickets en attente d'allumage",
  }),
  Object.freeze({
    id: 'en_preparation',
    titre: 'En préparation',
    couleur: 'prep',
    accroche: 'Feux allumés · dressage en cours',
  }),
  Object.freeze({
    id: 'pret_passe',
    titre: 'Prêt au passe',
    couleur: 'ready',
    accroche: 'À clocher puis servir en salle',
  }),
]);

/** Onglets de filtrage par catégorie du bandeau haut. */
export const FILTRES_KDS = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous' }),
  Object.freeze({ id: 'braises', libelle: 'Braises & Grillades' }),
  Object.freeze({ id: 'vapeurs', libelle: 'Vapeurs & Sauces' }),
  Object.freeze({ id: 'passe', libelle: 'Passe' }),
]);

/** Filtre par état : restreint le flux à une colonne du passe. */
export const ETATS_KDS = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous' }),
  Object.freeze({ id: 'a_lancer', libelle: 'À lancer' }),
  Object.freeze({ id: 'en_preparation', libelle: 'En préparation' }),
  Object.freeze({ id: 'pret_passe', libelle: 'Prêt au passe' }),
]);

/** Bandeau d'en-tête du passe. */
export const SERVICE_KDS = Object.freeze({
  passe: 'Passe Central',
  service: 'Service Déjeuner · Douala',
});

/** Au-delà de ce seuil, un ticket en préparation est signalé urgent. */
export const SEUIL_URGENT = 15;

/**
 * Tickets de démonstration. `minutes` alimente le minuteur et l'urgence,
 * `categorie` le filtrage, `alerte` les consignes de dressage.
 */
const TICKETS_KDS = Object.freeze([
  Object.freeze({
    id: 'TK-1082',
    numero: '04',
    couverts: 3,
    salle: 'Salle Climatissée',
    colonne: 'a_lancer',
    minutes: 3,
    categorie: 'vapeurs',
    articles: Object.freeze([
      Object.freeze({
        id: 'ndole-crevettes',
        nom: 'Ndolé Royal Crevettes',
        quantite: 2,
        detail: 'Accompagnement : Miondo vapeur • Plantain mûr',
        alerte: Object.freeze({ texte: 'SANS PIMENT', ton: 'crimson' }),
      }),
      Object.freeze({
        id: 'dg-special',
        nom: 'Poulet DG Spécial',
        quantite: 1,
        detail: 'Rondelles de plantain doré, petits légumes du pays',
        alerte: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1085',
    numero: '11',
    couverts: 2,
    salle: 'Terrasse VIP',
    colonne: 'a_lancer',
    minutes: 1,
    categorie: 'vapeurs',
    articles: Object.freeze([
      Object.freeze({
        id: 'taro-sauce-jaune',
        nom: 'Taro Sauce Jaune',
        quantite: 2,
        detail: 'Garniture : Tripes • Peau de bœuf fondante',
        alerte: Object.freeze({ texte: 'SAUCE TRÈS CHAUDE', ton: 'gold' }),
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1077',
    numero: '02',
    couverts: 4,
    salle: 'Salon Banquette',
    colonne: 'en_preparation',
    minutes: 22,
    categorie: 'braises',
    articles: Object.freeze([
      Object.freeze({
        id: 'capitaine-braise-geant',
        nom: 'Capitaine Braisé Géant',
        quantite: 1,
        detail: 'Garniture : Double Alloco • Sauces gingembre & piment',
        alerte: Object.freeze({
          texte: 'PEAU BIEN CROUSTILLANTE',
          ton: 'crimson',
        }),
      }),
      Object.freeze({
        id: 'koki-haricots-rouges',
        nom: 'Koki de Haricots Rouges',
        quantite: 1,
        detail: 'Servi en papillote traditionnelle de bananier',
        alerte: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1080',
    numero: '08',
    couverts: 2,
    salle: 'Salle Climatissée',
    colonne: 'en_preparation',
    minutes: 11,
    categorie: 'vapeurs',
    articles: Object.freeze([
      Object.freeze({
        id: 'ndole-viande-fumee',
        nom: 'Ndolé Viande Fumée',
        quantite: 2,
        detail: 'Accompagnement : Alloco doré • Bâtons de manioc',
        alerte: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1081',
    numero: '15',
    couverts: 5,
    salle: "Grande Table d'Hôte",
    colonne: 'en_preparation',
    minutes: 7,
    categorie: 'braises',
    articles: Object.freeze([
      Object.freeze({
        id: 'poulet-dg-tradition',
        nom: 'Poulet DG Tradition',
        quantite: 3,
        detail: 'Plantains mûrs mijotés, gésiers et haricots verts',
        alerte: null,
      }),
      Object.freeze({
        id: 'bar-entier-grille',
        nom: 'Bar Entier Grillé aux Épices',
        quantite: 1,
        detail: 'Piment vert en coupelle séparée',
        alerte: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1075',
    numero: '06',
    couverts: 2,
    salle: 'Patio Extérieur',
    colonne: 'pret_passe',
    minutes: 0,
    categorie: 'braises',
    articles: Object.freeze([
      Object.freeze({
        id: 'capitaine-braise-special',
        nom: 'Capitaine Braisé Spécial',
        quantite: 1,
        detail: "Plateau d'argent • Alloco & Miondo chauds",
        alerte: null,
      }),
      Object.freeze({
        id: 'koki-bamileke',
        nom: 'Koki Bamiléké Pur',
        quantite: 1,
        detail: 'Huile de palme rouge vierge, vapeur parfaite',
        alerte: null,
      }),
    ]),
  }),
  Object.freeze({
    id: 'TK-1076',
    numero: '09',
    couverts: 1,
    salle: 'Comptoir Bar',
    colonne: 'pret_passe',
    minutes: 2,
    categorie: 'vapeurs',
    articles: Object.freeze([
      Object.freeze({
        id: 'ndole-viande-fumee-royal',
        nom: 'Ndolé Royal Viande Fumée',
        quantite: 1,
        detail: 'Plantains mûrs • Piment doux',
        alerte: null,
      }),
    ]),
  }),
]);

/** Actions proposées par colonne (libellé + icône). */
const ACTIONS_KDS = Object.freeze({
  a_lancer: Object.freeze({
    libelle: 'LANCER LA PRÉPARATION',
    icone: 'play_arrow',
    ton: 'or',
  }),
  en_preparation: Object.freeze({
    libelle: 'MARQUER PRÊT AU PASSE',
    icone: 'done_all',
    ton: 'sage',
  }),
  pret_passe: Object.freeze({
    libelle: 'SERVIR EN SALLE',
    icone: 'room_service',
    ton: 'sombre',
  }),
});

function formaterMinuteur(minutes) {
  return `${String(minutes).padStart(2, '0')} min`;
}

/**
 * Complète un ticket avec ce qui doit être affiché : urgence, minuteur et
 * action. Le rendu reste ainsi purement décoratif.
 */
function enrichirTicket(ticket) {
  const urgent =
    ticket.colonne === 'en_preparation' && ticket.minutes >= SEUIL_URGENT;

  let minuteur;
  if (ticket.colonne === 'pret_passe') {
    minuteur = {
      icone: 'check_circle',
      texte:
        ticket.minutes < 2 ? 'À clocher' : `Prêt (${ticket.minutes}m)`,
      ton: 'ready',
    };
  } else {
    minuteur = {
      icone: urgent ? 'warning' : 'timer',
      texte: formaterMinuteur(ticket.minutes),
      ton: urgent ? 'crimson' : 'prep',
    };
  }

  return {
    ...ticket,
    urgent,
    minuteur,
    action: ACTIONS_KDS[ticket.colonne],
  };
}

function correspondAuFiltre(ticket, filtre) {
  if (filtre === 'tous') return true;
  if (filtre === 'passe') return ticket.colonne === 'pret_passe';
  return ticket.categorie === filtre;
}

function correspondALEta(ticket, etat) {
  return etat === 'tous' || ticket.colonne === etat;
}

/** Tickets du flux cuisine (copie fidèle des données figées). */
export function getTicketsKds() {
  return TICKETS_KDS.map((ticket) => ({
    ...ticket,
    articles: ticket.articles.map((article) => ({ ...article })),
  }));
}

/** États du flux avec leur nombre de tickets, pour le filtre du passe. */
export function getEtatsKds(tickets = []) {
  return ETATS_KDS.map((etat) => ({
    ...etat,
    nombre:
      etat.id === 'tous'
        ? tickets.length
        : tickets.filter((ticket) => ticket.colonne === etat.id).length,
  }));
}

/**
 * Répartit les tickets par colonne selon la catégorie et l'état actifs.
 * Chaque ticket est enrichi pour l'affichage.
 */
export function getColonnesKds(tickets = [], filtre = 'tous', etat = 'tous') {
  return COLONNES_KDS.map((colonne) => ({
    ...colonne,
    tickets: tickets
      .filter(
        (ticket) =>
          ticket.colonne === colonne.id &&
          correspondAuFiltre(ticket, filtre) &&
          correspondALEta(ticket, etat),
      )
      .map(enrichirTicket),
  }));
}

/** Compteurs du bandeau : commandes actives et moyenne de préparation. */
export function getMetriquesKds(tickets = []) {
  const enPreparation = tickets.filter(
    (ticket) => ticket.colonne === 'en_preparation',
  );
  const moyenne = enPreparation.length
    ? Math.round(
        enPreparation.reduce((total, ticket) => total + ticket.minutes, 0) /
          enPreparation.length,
      )
    : 0;

  return {
    actives: tickets.length,
    moyennePreparation: moyenne,
  };
}

/** Légende du pied de page : ce qui attend la brigade. */
export function getLegendeKds(tickets = []) {
  return {
    prets: tickets.filter((ticket) => ticket.colonne === 'pret_passe').length,
    enCuisson: tickets.filter(
      (ticket) => ticket.colonne === 'en_preparation',
    ).length,
    urgents: tickets.filter(
      (ticket) =>
        ticket.colonne === 'en_preparation' && ticket.minutes >= SEUIL_URGENT,
    ).length,
  };
}

/** Colonne suivante du flux, ou `null` si le ticket est servi. */
export function colonneSuivante(colonneId) {
  if (colonneId === 'a_lancer') return 'en_preparation';
  if (colonneId === 'en_preparation') return 'pret_passe';
  return null;
}
