/**
 * Modèle « service » — espace serveur branché sur l'API réelle.
 *
 * Les appels serveur viennent de `GET /api/staff/calls`, le plan de salle des
 * sessions réelles (`GET /api/staff/sessions`) et des commandes réelles
 * (`GET /api/staff/orders`). Ce module ne garde aucune donnée de service en dur :
 * il expose les constantes d'interface et les adaptateurs qui traduisent les
 * DTO du backend (`OrderResponse`, `ClientSessionResponse`, `ServerCallResponse`)
 * vers les formes attendues par les vues.
 */

import { get, patch, post, put } from './apiClient';
import { getTableByNumero, normaliserNumeroTable } from './tableModel';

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

/** Correspondance statut backend (`OrderStatus`) → statut d'affichage service. */
export const STATUTS_COMMANDE_SERVICE = Object.freeze({
  PENDING: 'a_valider',
  SENT_TO_KITCHEN: 'envoyee',
  PREPARING: 'envoyee',
  COMPLETED: 'servie',
  REJECTED: 'refusee',
  CANCELLED: 'annulee',
});

/** Gabarit d'affichage d'une priorité de salle selon son statut. */
const PRIORITE_PAR_STATUT = Object.freeze({
  [STATUTS_SERVICE.A_VERIFIER]: Object.freeze({
    badge: 'À vérifier',
    icone: 'restaurant',
    action: 'Vérifier',
  }),
  [STATUTS_SERVICE.EN_CUISINE]: Object.freeze({
    badge: 'En cuisine',
    icone: 'soup_kitchen',
    action: null,
  }),
  [STATUTS_SERVICE.A_ENCAISSER]: Object.freeze({
    badge: 'Note demandée',
    icone: 'credit_card',
    action: 'Encaisser',
  }),
  [STATUTS_SERVICE.SEREIN]: Object.freeze({
    badge: 'Service en cours',
    icone: 'check_circle',
    action: null,
  }),
});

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

export const CITATION_SERVICE =
  '« Le raffinement réside dans la précision du geste discret. »';

// ---------- API du personnel (serveur) ----------

/** Sessions client actives, éventuellement filtrées par table. */
export function listerSessionsStaffApi(token, { tableId, ...options } = {}) {
  const query = tableId ? `?tableId=${encodeURIComponent(tableId)}` : '';
  return get(`/api/staff/sessions${query}`, { ...options, token });
}

/** Commandes visibles par le rôle, éventuellement filtrées par statut backend. */
export function listerCommandesStaffApi(token, { statut, ...options } = {}) {
  const query = statut ? `?status=${encodeURIComponent(statut)}` : '';
  return get(`/api/staff/orders${query}`, { ...options, token });
}

/** Vrai si au moins un client a une session active sur la table de la commande. */
export function verifierPresenceCommandeApi(id, token, options = {}) {
  return get(`/api/staff/orders/${encodeURIComponent(id)}/presence`, {
    ...options,
    token,
  });
}

/** Transition de statut d'une commande (envoi cuisine, refus). */
export function changerStatutCommandeApi(id, { statut, motif }, token) {
  return patch(
    `/api/staff/orders/${encodeURIComponent(id)}/status`,
    { status: statut, reason: motif ?? null },
    { token },
  );
}

/** Modification des lignes d'une commande (ajustement serveur). */
export function modifierCommandeApi(id, corps, token) {
  return put(`/api/staff/orders/${encodeURIComponent(id)}`, corps, { token });
}

/** Valide le paiement d'une session : la table est libérée (CLOSED). */
export function validerPaiementSessionApi(id, token) {
  return post(
    `/api/staff/sessions/${encodeURIComponent(id)}/payment`,
    undefined,
    { token },
  );
}

/** Réinitialise manuellement une session (fermeture sans paiement). */
export function reinitialiserSessionApi(id, token) {
  return post(
    `/api/staff/sessions/${encodeURIComponent(id)}/reset`,
    undefined,
    { token },
  );
}

// ---------- Données de référence (résolution des libellés) ----------

/** Tables actives (publiques) : permet de passer d'un `tableId` à un numéro. */
export function listerTablesPubliquesApi(options = {}) {
  return get('/api/public/tables', options);
}

/** Catalogue staff complet : sert à résoudre le nom des plats commandés. */
export function listerPlatsStaffApi(token, options = {}) {
  return get('/api/staff/menu/dishes', { ...options, token });
}

/** Accompagnements partagés : sert à résoudre le détail d'une ligne. */
export function listerAccompagnementsStaffApi(token, options = {}) {
  return get('/api/staff/menu/accompaniments', { ...options, token });
}

// ---------- Adaptateurs DTO → vue ----------

export function calculerTotalCommande(articles = []) {
  return articles.reduce(
    (total, article) => total + article.prix * article.quantite,
    0,
  );
}

export function compterArticlesCommande(articles = []) {
  return articles.reduce((total, article) => total + article.quantite, 0);
}

function numeroDepuisValeur(valeur) {
  return normaliserNumeroTable(valeur) ?? String(valeur ?? '');
}

function formaterHeure(valeur) {
  const date = new Date(valeur ?? '');
  if (Number.isNaN(date.getTime())) return '—';
  return date.toLocaleTimeString('fr-FR', {
    hour: '2-digit',
    minute: '2-digit',
  });
}

function formaterTempsRelatif(valeur, maintenant = Date.now()) {
  const date = Date.parse(valeur ?? '');
  if (!Number.isFinite(date)) return '—';

  const minutes = Math.max(0, Math.floor((maintenant - date) / 60000));
  if (minutes < 1) return "à l'instant";
  if (minutes < 60) return `il y a ${minutes} min`;

  return `il y a ${Math.floor(minutes / 60)} h`;
}

function detailArticle(item, accompagnementsParId) {
  const noms = (item?.accompanimentIds ?? [])
    .map((id) => accompagnementsParId?.get(String(id))?.name)
    .filter(Boolean);

  if (noms.length) return `Accompagnement : ${noms.join(', ')}`;
  return item?.notes ? item.notes : '';
}

/**
 * Convertit un `OrderResponse` en commande de service.
 * `platsParId` et `accompagnementsParId` sont des `Map` d'identifiants vers les
 * entités staff, utilisées pour retrouver le nom du plat et le détail des garnitures.
 */
export function adapterCommandeApi(
  commande,
  { platsParId, accompagnementsParId, maintenant = Date.now() } = {},
) {
  if (!commande) return null;

  const numero = numeroDepuisValeur(commande.tableNumber);
  const table = getTableByNumero(numero);
  const articles = (commande.items ?? [])
    .filter((item) => !item.cancelled)
    .map((item) => {
      const plat = platsParId?.get(String(item.dishId));

      return {
        id: String(item.id ?? ''),
        platId: String(item.dishId ?? ''),
        nom: plat?.name ?? 'Plat',
        quantite: item.quantity ?? 1,
        prix: Number(item.unitPrice ?? 0),
        detail: detailArticle(item, accompagnementsParId),
        remplacement: null,
        image: plat?.imageUrl ?? null,
        optionIds: (item.optionIds ?? []).map(String),
        accompanimentIds: (item.accompanimentIds ?? []).map(String),
        notes: item.notes ?? '',
      };
    });

  return {
    id: String(commande.id ?? ''),
    numero,
    table,
    convives: table?.capacite ?? 2,
    arrivee: formaterTempsRelatif(commande.createdAt, maintenant),
    transmiseA: formaterHeure(commande.updatedAt ?? commande.createdAt),
    note: commande.notes ?? '',
    statut: STATUTS_COMMANDE_SERVICE[commande.status] ?? 'a_valider',
    statutApi: commande.status,
    motifRefus: commande.rejectionReason ?? '',
    articles,
    total: Number(commande.total ?? calculerTotalCommande(articles)),
    nbArticles: compterArticlesCommande(articles),
    sessionId: commande.sessionId ? String(commande.sessionId) : null,
    createdAt: commande.createdAt ?? null,
  };
}

function statutPriorite(commandes) {
  if (commandes.some((commande) => commande.statutApi === 'PENDING')) {
    return STATUTS_SERVICE.A_VERIFIER;
  }
  if (
    commandes.some(
      (commande) =>
        commande.statutApi === 'SENT_TO_KITCHEN' ||
        commande.statutApi === 'PREPARING',
    )
  ) {
    return STATUTS_SERVICE.EN_CUISINE;
  }
  if (commandes.some((commande) => commande.statutApi === 'COMPLETED')) {
    return STATUTS_SERVICE.A_ENCAISSER;
  }
  return STATUTS_SERVICE.SEREIN;
}

function detailPriorite(articles, total) {
  if (!articles.length) return 'Aucun article';

  const extrait = articles
    .slice(0, 3)
    .map((article) => `${article.quantite} ${article.nom}`)
    .join(', ');
  const reste = articles.length > 3 ? ` +${articles.length - 3}` : '';

  return `${extrait}${reste} · ${total.toLocaleString('fr-FR')} F`;
}

/** Regroupe les commandes par table pour construire les priorités de salle. */
export function construirePriorites(commandes = []) {
  const parNumero = new Map();

  for (const commande of commandes) {
    if (!commande?.numero || commande.statut === 'annulee') continue;
    const liste = parNumero.get(commande.numero) ?? [];
    liste.push(commande);
    parNumero.set(commande.numero, liste);
  }

  return [...parNumero.entries()]
    .sort(([a], [b]) => String(a).localeCompare(String(b)))
    .map(([numero, liste]) => {
      const statut = statutPriorite(liste);
      const gabarit = PRIORITE_PAR_STATUT[statut];
      const table = getTableByNumero(numero);
      const articles = liste.flatMap((commande) => commande.articles);
      const total = liste.reduce(
        (somme, commande) => somme + (Number(commande.total) || 0),
        0,
      );

      return {
        numero,
        nom: table?.nom ?? 'Table',
        serveur: table?.serveur ?? '',
        convives: table?.capacite ?? 2,
        total,
        statut,
        badge: gabarit.badge,
        detail: detailPriorite(articles, total),
        icone: gabarit.icone,
        action: gabarit.action,
      };
    });
}

/**
 * Construit les additions à encaisser à partir des sessions actives.
 * `tablesParId` est une `Map` tableId → numéro lisible (via `/api/public/tables`).
 */
export function construireEncaissements({
  sessions = [],
  commandes = [],
  tablesParId,
} = {}) {
  return sessions
    .filter((session) => session?.status === 'ACTIVE')
    .map((session) => {
      const id = String(session.id ?? '');
      const commandesSession = commandes.filter(
        (commande) => commande.sessionId === id,
      );
      const numero = numeroDepuisValeur(
        tablesParId?.get(String(session.tableId)),
      );
      const table = getTableByNumero(numero);
      const total = commandesSession.reduce(
        (somme, commande) => somme + (Number(commande.total) || 0),
        0,
      );

      return {
        id,
        numero,
        nom: table?.nom ?? 'Table',
        convives: table?.capacite ?? 2,
        total,
        note: `#2026-${numero}`,
        statut: 'a_encaisser',
        detail: `${commandesSession.length} commande${
          commandesSession.length > 1 ? 's' : ''
        } · Table ${numero}`,
        commandes: commandesSession.map((commande) => commande.id),
      };
    })
    .filter(
      (encaissement) => encaissement.numero && encaissement.commandes.length > 0,
    )
    .sort((a, b) => String(a.numero).localeCompare(String(b.numero)));
}

/** Agrège les articles d'une addition pour l'affichage de son détail. */
export function commandeDepuisEncaissement(encaissement, commandes = []) {
  if (!encaissement) return null;

  const articles = commandes
    .filter((commande) => encaissement.commandes?.includes(commande.id))
    .flatMap((commande) => commande.articles);

  return {
    id: encaissement.id,
    numero: encaissement.numero,
    convives: encaissement.convives,
    articles,
    note: encaissement.note,
    statut: 'servie',
    total: Number(encaissement.total) || calculerTotalCommande(articles),
    nbArticles: compterArticlesCommande(articles),
  };
}

/**
 * Convertit un appel renvoyé par l'API (`ServerCallResponse`) au format
 * attendu par `AppelsView`. Le backend fournit `tableNumber` ; `minutes` et
 * `urgence` sont recalculés à partir de `calledAt` pour que le fil reste
 * juste entre deux rafraîchissements.
 */
export function adapterAppelApi(appel, maintenant = Date.now()) {
  const numero = numeroDepuisValeur(appel?.tableNumber);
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

/** Synthèse du service : tables actives, en cuisine, à encaisser et appels. */
export function getSyntheseService(
  appels = [],
  priorites = [],
  encaissements = [],
) {
  return {
    actives: priorites.length,
    enCuisine: priorites.filter(
      (priorite) => priorite.statut === STATUTS_SERVICE.EN_CUISINE,
    ).length,
    aEncaisser: encaissements.length,
    appels: appels.length,
  };
}
