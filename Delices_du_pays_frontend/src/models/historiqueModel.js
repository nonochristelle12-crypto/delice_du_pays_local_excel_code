/**
 * Modèle « Historique des Commandes Livrées » — espace Direction.
 * Aucun backend : les tickets livrés du service, leurs horodatages de
 * brigade et les filtres d'archives sont simulés localement.
 * Aucune dépendance à React ni à l'affichage.
 */

import { formatPrix } from './platModel';

/** Métriques synthétiques du service (bandeau KPI). */
export const METRIQUES_HISTORIQUE = Object.freeze({
  total: 48,
  tempsMoyen: 16,
  chiffre: 642500,
  tauxService: 99.2,
  affiches: 4,
});

/** Périodes proposées par la barre de filtres. */
export const PERIODES_HISTORIQUE = Object.freeze([
  Object.freeze({ id: 'aujourdhui', libelle: 'Aujourd’hui (Midi & Soir)' }),
  Object.freeze({ id: 'hier', libelle: 'Hier' }),
  Object.freeze({ id: 'semaine', libelle: '7 derniers jours' }),
  Object.freeze({ id: 'perso', libelle: 'Personnalisé' }),
]);

/** Zones de salle (puces de filtrage). */
export const ZONES_HISTORIQUE = Object.freeze([
  Object.freeze({ id: 'toutes', libelle: 'Toutes les zones' }),
  Object.freeze({ id: 'salle', libelle: 'Salle Climatisée (22)' }),
  Object.freeze({ id: 'terrasse', libelle: 'Terrasse VIP (14)' }),
  Object.freeze({ id: 'patio', libelle: 'Patio Extérieur (8)' }),
  Object.freeze({ id: 'bar', libelle: 'Comptoir Bar (4)' }),
]);

/** Serveurs du service (puces de filtrage). */
export const SERVEURS_HISTORIQUE = Object.freeze([
  Object.freeze({ id: 'tous', libelle: 'Tous (4)' }),
  Object.freeze({ id: 'paul', libelle: 'Paul M.' }),
  Object.freeze({ id: 'chantal', libelle: 'Chantal E.' }),
  Object.freeze({ id: 'yannick', libelle: 'Yannick B.' }),
]);

/** Options de tri du flux de tickets. */
export const TRIS_HISTORIQUE = Object.freeze([
  Object.freeze({ id: 'recent', libelle: 'Plus récentes d’abord' }),
  Object.freeze({ id: 'ancien', libelle: 'Plus anciennes d’abord' }),
]);

/**
 * Tickets livrés du service. `jour` alimente le filtre de période,
 * `recherche` la recherche plein texte, `suivi` le tracker de parcours.
 */
const TICKETS = Object.freeze([
  Object.freeze({
    id: 'tk-1076',
    numero: '#TK-1076',
    table: 'Table 09',
    zone: 'bar',
    zoneLibelle: 'Comptoir Bar',
    serveur: 'Paul M.',
    serveurId: 'paul',
    rang: 'Rang A',
    jour: 'aujourdhui',
    livraison: '15:39',
    total: 24500,
    couverts: 2,
    reglement: 'Espèces • Soldé',
    articles: Object.freeze([
      Object.freeze({
        quantite: 2,
        nom: 'Ndolé Royal Crevettes & Viande Fumée',
        accompagnements: 'Miondo vapeur de Douala & Plantains mûrs tapés',
        prix: 17000,
      }),
      Object.freeze({
        quantite: 1,
        nom: 'Koki de Haricots Rouges à l’Huile de Palme Chaude',
        accompagnements: 'Bananes plantains braisées',
        prix: 7500,
      }),
    ]),
    suivi: Object.freeze({
      commande: '15:20',
      cuisine: '15:22',
      livre: '15:39',
      duree: '17 min totale',
    }),
    timeline: Object.freeze([
      Object.freeze({ libelle: 'Saisie Commande (Table)', heure: '15:20:12' }),
      Object.freeze({ libelle: 'Reçu Écran KDS Cuisine', heure: '15:22:04' }),
      Object.freeze({
        libelle: 'Prise en charge Chef Sauces',
        heure: '15:23:18',
      }),
      Object.freeze({ libelle: 'Prêt au Passe (Cloche sonnée)', heure: '15:37:45' }),
      Object.freeze({
        libelle: 'Servi en Salle par Paul',
        heure: '15:39:10',
        final: true,
      }),
    ]),
    performance: Object.freeze([
      Object.freeze({
        libelle: 'Poste Vapeurs & Sauces',
        valeur: '14 min',
        pourcentage: 70,
        ton: 'gold',
      }),
      Object.freeze({
        libelle: 'Passe & Cloche en table',
        valeur: '1 min 25s',
        pourcentage: 95,
        ton: 'sage',
      }),
    ]),
    recherche:
      'tk-1076 table 09 comptoir bar paul m ndole royal crevettes viande fumee koki haricots rouges',
  }),
  Object.freeze({
    id: 'tk-1075',
    numero: '#TK-1075',
    table: 'Table 04',
    zone: 'terrasse',
    zoneLibelle: 'Terrasse VIP',
    serveur: 'Chantal E.',
    serveurId: 'chantal',
    rang: 'Rang B',
    jour: 'aujourdhui',
    livraison: '15:31',
    total: 34000,
    couverts: 3,
    reglement: 'Mobile Money • Soldé',
    articles: Object.freeze([
      Object.freeze({
        quantite: 1,
        nom: 'Capitaine Braisé Spécial du Wouri aux Épices Sauvages',
        accompagnements: 'Bâtons de Bobolo & Alloco doré',
        note: 'Note Chef : Peau bien croustillante, piment à part',
        prix: 18500,
      }),
      Object.freeze({
        quantite: 1,
        nom: 'Poulet DG Tradition Prestige',
        accompagnements:
          'Poivrons multicolores, carottes glacées, plantains fondants du Haut-Nkam',
        prix: 15500,
      }),
    ]),
    suivi: Object.freeze({
      commande: '15:10',
      cuisine: '15:12',
      livre: '15:31',
      duree: '19 min totale',
    }),
    timeline: Object.freeze([
      Object.freeze({ libelle: 'Saisie Commande (Table)', heure: '15:10:05' }),
      Object.freeze({ libelle: 'Reçu Écran KDS Cuisine', heure: '15:12:11' }),
      Object.freeze({
        libelle: 'Prise en charge Chef Braises',
        heure: '15:14:02',
      }),
      Object.freeze({ libelle: 'Prêt au Passe (Cloche sonnée)', heure: '15:28:33' }),
      Object.freeze({
        libelle: 'Servi en Salle par Chantal',
        heure: '15:31:20',
        final: true,
      }),
    ]),
    performance: Object.freeze([
      Object.freeze({
        libelle: 'Poste Braises & Grillades',
        valeur: '16 min',
        pourcentage: 78,
        ton: 'gold',
      }),
      Object.freeze({
        libelle: 'Passe & Cloche en table',
        valeur: '2 min 47s',
        pourcentage: 84,
        ton: 'sage',
      }),
    ]),
    recherche:
      'tk-1075 table 04 terrasse vip chantal e capitaine braise wouri poulet dg tradition prestige',
  }),
  Object.freeze({
    id: 'tk-1072',
    numero: '#TK-1072',
    table: 'Table 06',
    zone: 'patio',
    zoneLibelle: 'Patio Extérieur',
    serveur: 'Yannick B.',
    serveurId: 'yannick',
    rang: 'Rang B',
    jour: 'aujourdhui',
    livraison: '15:15',
    total: 19000,
    couverts: 2,
    reglement: 'Espèces • Soldé',
    articles: Object.freeze([
      Object.freeze({
        quantite: 1,
        nom: 'Taro Sauce Jaune à l’Huile de Palme & Poivre de Penja',
        accompagnements:
          'Tripes sélectionnées, peau de bœuf fumée & champignons sauvages',
        note: 'Note : Sauce très onctueuse, servir bien fumant',
        prix: 12000,
      }),
      Object.freeze({
        quantite: 1,
        nom: 'Koki de Haricots Rouges Gourmand',
        accompagnements: 'Miondo vapeur',
        prix: 7000,
      }),
    ]),
    suivi: Object.freeze({
      commande: '15:02',
      cuisine: '15:04',
      livre: '15:15',
      duree: '11 min totale',
    }),
    timeline: Object.freeze([
      Object.freeze({ libelle: 'Saisie Commande (Table)', heure: '15:02:40' }),
      Object.freeze({ libelle: 'Reçu Écran KDS Cuisine', heure: '15:04:02' }),
      Object.freeze({
        libelle: 'Prise en charge Chef Sauces',
        heure: '15:05:51',
      }),
      Object.freeze({ libelle: 'Prêt au Passe (Cloche sonnée)', heure: '15:12:09' }),
      Object.freeze({
        libelle: 'Servi en Salle par Yannick',
        heure: '15:15:33',
        final: true,
      }),
    ]),
    performance: Object.freeze([
      Object.freeze({
        libelle: 'Poste Vapeurs & Sauces',
        valeur: '8 min',
        pourcentage: 62,
        ton: 'gold',
      }),
      Object.freeze({
        libelle: 'Passe & Cloche en table',
        valeur: '1 min 12s',
        pourcentage: 92,
        ton: 'sage',
      }),
    ]),
    recherche:
      'tk-1072 table 06 patio exterieur yannick b taro sauce jaune poivre penja koki haricots gourmand',
  }),
  Object.freeze({
    id: 'tk-1068',
    numero: '#TK-1068',
    table: 'Table 12',
    zone: 'salle',
    zoneLibelle: 'Salle Climatisée',
    serveur: 'Nadine T.',
    serveurId: 'nadine',
    rang: 'Rang C',
    jour: 'aujourdhui',
    livraison: '14:52',
    total: 31000,
    couverts: 4,
    reglement: 'Carte bancaire • Soldé',
    articles: Object.freeze([
      Object.freeze({
        quantite: 2,
        nom: 'Poulet DG Tradition Prestige',
        accompagnements: 'Plantains sautés, poivrons caramélisés',
        prix: 31000,
      }),
    ]),
    suivi: Object.freeze({
      commande: '14:36',
      cuisine: '14:38',
      livre: '14:52',
      duree: '14 min totale',
    }),
    timeline: Object.freeze([
      Object.freeze({ libelle: 'Saisie Commande (Table)', heure: '14:36:22' }),
      Object.freeze({ libelle: 'Reçu Écran KDS Cuisine', heure: '14:38:07' }),
      Object.freeze({
        libelle: 'Prise en charge Chef Braises',
        heure: '14:39:44',
      }),
      Object.freeze({ libelle: 'Prêt au Passe (Cloche sonnée)', heure: '14:49:58' }),
      Object.freeze({
        libelle: 'Servi en Salle par Nadine',
        heure: '14:52:16',
        final: true,
      }),
    ]),
    performance: Object.freeze([
      Object.freeze({
        libelle: 'Poste Braises & Grillades',
        valeur: '10 min',
        pourcentage: 66,
        ton: 'gold',
      }),
      Object.freeze({
        libelle: 'Passe & Cloche en table',
        valeur: '1 min 38s',
        pourcentage: 90,
        ton: 'sage',
      }),
    ]),
    recherche:
      'tk-1068 table 12 salle climatisee nadine t poulet dg tradition prestige',
  }),
]);

function formaterRecherche(valeur = '') {
  return valeur
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}

/** Complète un ticket avec ce qui doit être affiché (statut, total, suivi). */
function enrichirTicket(ticket) {
  return {
    ...ticket,
    statutLibelle: `Livrée & Servie (${ticket.livraison})`,
    totalAffiche: `${formatPrix(ticket.total)} FCFA`,
    articles: ticket.articles.map((article) => ({
      ...article,
      prixAffiche: `${formatPrix(article.prix)} FCFA`,
    })),
  };
}

/** Flux complet des tickets livrés (copie fidèle des données figées). */
export function getTicketsHistorique() {
  return TICKETS.map((ticket) => ({ ...ticket }));
}

/**
 * Tickets filtrés par recherche, période, zone et serveur, puis triés
 * selon l'ordre demandé et prêts pour l'affichage.
 */
export function getTicketsFiltres(
  tickets = [],
  {
    recherche = '',
    periode = 'aujourdhui',
    zone = 'toutes',
    serveur = 'tous',
    tri = 'recent',
  } = {},
) {
  const requete = formaterRecherche(recherche.trim());

  const resultat = tickets
    .filter((ticket) => periode === 'semaine' || ticket.jour === periode)
    .filter((ticket) => zone === 'toutes' || ticket.zone === zone)
    .filter((ticket) => serveur === 'tous' || ticket.serveurId === serveur)
    .filter(
      (ticket) =>
        !requete ||
        formaterRecherche(`${ticket.numero} ${ticket.recherche}`).includes(
          requete,
        ),
    );

  if (tri === 'ancien') {
    resultat.reverse();
  }

  return resultat.map(enrichirTicket);
}

/** Retrouve un ticket livré par identifiant, prêt pour la fiche détaillée. */
export function getTicketParId(tickets = [], id) {
  const ticket = tickets.find((element) => element.id === id);
  return ticket ? enrichirTicket(ticket) : null;
}

/** Message de confirmation associé à une action d'archivage. */
export function messageArchivage(action) {
  const messages = {
    rappeler: 'Ticket rappelé en cuisine — priorité ajoutée au KDS.',
    export: 'Rapport d’archives (.CSV / .PDF) généré.',
    bon: 'Bon de table envoyé à l’impression.',
    recu: 'Reçu client réimprimé.',
    annuler: 'Archivage annulé — ticket renvoyé au KDS.',
  };
  return messages[action] ?? 'Action enregistrée.';
}
