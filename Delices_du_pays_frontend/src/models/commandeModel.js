/**
 * Modèle des commandes client.
 *
 * Deux représentations cohabitent :
 * - la **réponse brute** de l'API (`OrderResponse`) est mise en cache telle
 *   quelle dans `localStorage` pour l'affichage hors-ligne ;
 * - la **commande adaptée** est la forme consommée par les vues : numéro
 *   court, statut d'affichage, articles enrichis depuis le menu courant.
 *
 * Le backend ne renvoie que `dishId` et `optionIds` dans les lignes : le nom
 * et l'image sont résolus ici via le catalogue (`platModel`). C'est le
 * contournement prévu par le rapport d'intégration tant que `dishName`
 * n'est pas exposé côté serveur.
 */

import feuille from '../assets/images/feuille.jpg';
import { get, post } from './apiClient';
import { getPlatById } from './platModel';
import { getTableByNumero } from './tableModel';

export const CLE_COMMANDES = 'delices-commandes';

export const ETAPES_SUIVI = Object.freeze([
  {
    numero: 1,
    titre: 'En attente',
    icone: 'check',
    description: 'Validation en salle par le serveur.',
  },
  {
    numero: 2,
    titre: 'En préparation',
    icone: 'cooking',
    description: 'Cuisson mijotée et dressage soigné par le Chef.',
  },
  {
    numero: 3,
    titre: 'Terminée',
    icone: 'room_service',
    description: 'Prête et servie à votre table avec nos égards.',
  },
]);

const LIBELLES_ETAPES = Object.freeze({
  terminee: {
    1: 'Validée',
    2: 'Prête',
    3: 'Servie',
  },
  active: {
    1: 'En cours',
    2: 'En cours',
    3: 'Servie',
  },
});

function formaterHeureInterne(iso, separateur) {
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) return '';

  const heures = String(date.getHours()).padStart(2, '0');
  const minutes = String(date.getMinutes()).padStart(2, '0');
  return `${heures}${separateur}${minutes}`;
}

export function formaterHeure(iso) {
  return formaterHeureInterne(iso, ':');
}

export function formaterHeureLongue(iso) {
  return formaterHeureInterne(iso, 'h');
}

/** Statuts client visibles (le backend masque déjà SENT_TO_KITCHEN). */
export function estCommandeActive(commande) {
  return commande?.statut === 'PENDING' || commande?.statut === 'PREPARING';
}

export function estCommandeAnnulee(commande) {
  return commande?.statut === 'CANCELLED';
}

function etapeDepuisStatut(statut) {
  switch (statut) {
    case 'PENDING':
    case 'SENT_TO_KITCHEN':
    case 'REJECTED':
      return 1;
    case 'PREPARING':
      return 2;
    case 'COMPLETED':
      return 3;
    default:
      return 0;
  }
}

/** Identifiant court et lisible pour le ticket (« A1B2C3D4 »). */
export function numeroCourt(id) {
  return String(id ?? '')
    .replace(/-/g, '')
    .slice(0, 8)
    .toUpperCase();
}

function optionsDepuisIds(plat, optionIds) {
  if (!Array.isArray(optionIds)) return [];

  return optionIds
    .map((id) => plat?.options?.find((option) => option.id === id))
    .filter(Boolean)
    .map((option) => ({
      id: option.id,
      nom: option.nom,
      extraPrix: option.extraPrix,
    }));
}

function articleDepuisLigne(item) {
  const plat = getPlatById(item.dishId);
  const optionIds = Array.isArray(item.optionIds) ? item.optionIds : [];
  const options = optionsDepuisIds(plat, optionIds);
  const quantite = Number(item.quantity) || 0;
  const prixUnitaire = Number(item.unitPrice) || 0;

  return {
    ligneId: item.id,
    platId: item.dishId,
    id: item.dishId,
    nom: plat?.nom ?? 'Plat indisponible',
    image: plat?.image ?? feuille,
    type: plat?.type ?? 'plat',
    quantite,
    prixUnitaire,
    total: prixUnitaire * quantite,
    accompagnement: '',
    piment: '',
    options,
    optionIds,
    note: item.notes ?? '',
    annule: Boolean(item.cancelled),
    motifAnnulation: item.cancellationReason ?? '',
  };
}

/**
 * Transforme un `OrderResponse` en commande d'affichage.
 * Renvoie `null` si la réponse n'a pas d'identifiant exploitable.
 */
export function adapterCommande(brute) {
  if (!brute?.id) return null;

  const table = getTableByNumero(brute.tableNumber);
  const articles = (Array.isArray(brute.items) ? brute.items : []).map(
    articleDepuisLigne,
  );

  return {
    id: brute.id,
    numero: numeroCourt(brute.id),
    creeeLe: brute.createdAt,
    miseAJourLe: brute.updatedAt,
    statut: brute.status,
    etape: etapeDepuisStatut(brute.status),
    total: Number(brute.total) || 0,
    note: brute.notes ?? '',
    table: {
      numero:
        table?.numero ??
        (String(brute.tableNumber ?? '').padStart(2, '0') || '—'),
      nom: table?.nom ?? 'Table',
      serveur: table?.serveur ?? 'notre serveur',
    },
    articles,
    // `cancellable` n'existe pas encore côté backend : on retombe sur le
    // statut affiché, et un éventuel 409 est traité dans le contrôleur.
    annulable:
      typeof brute.cancellable === 'boolean'
        ? brute.cancellable
        : brute.status === 'PENDING',
    motifAnnulation: brute.cancellationReason ?? '',
  };
}

/**
 * Prépare les données du suivi : étape courante et timeline. Aucune
 * dépendance au rendu.
 */
export function getSuiviCommande(commande) {
  if (!commande) return null;

  const lanceeLe = formaterHeure(commande.creeeLe);

  if (estCommandeAnnulee(commande)) {
    return {
      lanceeLe,
      etapeCourante: 0,
      progressionLabel: 'Annulée',
      annulee: true,
      annulable: false,
      motifAnnulation: commande.motifAnnulation,
      etapes: ETAPES_SUIVI.map((etape) => ({
        ...etape,
        statut: 'a-venir',
        libelle: '',
        estimation: '',
      })),
    };
  }

  const etapeCourante = Math.min(3, Math.max(1, Number(commande.etape) || 1));
  const serveur = commande.table?.serveur ?? 'notre serveur';
  const heureValidation = formaterHeureLongue(commande.creeeLe);

  const etapes = ETAPES_SUIVI.map((etape) => {
    const statut =
      etape.numero < etapeCourante
        ? 'terminee'
        : etape.numero === etapeCourante
          ? 'active'
          : 'a-venir';

    let description = etape.description;
    if (etape.numero === 1) {
      description =
        statut === 'terminee'
          ? `Validée en salle par le serveur ${serveur} à ${heureValidation}`
          : `Le serveur ${serveur} vérifie votre commande en salle.`;
    }

    return {
      ...etape,
      statut,
      description,
      libelle: LIBELLES_ETAPES[statut]?.[etape.numero] ?? '',
      estimation: '',
    };
  });

  return {
    lanceeLe,
    etapeCourante,
    progressionLabel: `Étape ${etapeCourante} sur 3`,
    annulee: false,
    annulable: Boolean(commande.annulable),
    motifAnnulation: '',
    etapes,
  };
}

function estCommandeBruteValide(commande) {
  return Boolean(
    commande &&
      typeof commande === 'object' &&
      typeof commande.id === 'string' &&
      Array.isArray(commande.items) &&
      typeof commande.status === 'string',
  );
}

/** Cache local des réponses brutes (affichage immédiat / hors-ligne). */
export function chargerCommandes() {
  try {
    const brut = window.localStorage.getItem(CLE_COMMANDES);
    if (!brut) return [];

    const donnees = JSON.parse(brut);
    if (!Array.isArray(donnees)) return [];

    return donnees.filter(estCommandeBruteValide);
  } catch {
    return [];
  }
}

export function sauvegarderCommandes(commandes) {
  try {
    window.localStorage.setItem(CLE_COMMANDES, JSON.stringify(commandes));
  } catch {
    /* Stockage local indisponible : les commandes restent en mémoire. */
  }
}

export const CLE_ANNULATIONS_REFUSEES = 'delices-annulations-refusees';

/**
 * Commandes dont l'annulation a été refusée (409). Le backend masque
 * `SENT_TO_KITCHEN` en `PENDING` côté client et n'expose pas encore
 * `cancellable` : on retient localement le refus pour ne pas reproposer un
 * bouton qui échouera à chaque clic, y compris après rechargement de l'onglet.
 */
export function chargerAnnulationsRefusees() {
  try {
    const brut = window.sessionStorage.getItem(CLE_ANNULATIONS_REFUSEES);
    if (!brut) return new Set();

    const ids = JSON.parse(brut);
    return new Set(
      Array.isArray(ids) ? ids.filter((id) => typeof id === 'string') : [],
    );
  } catch {
    return new Set();
  }
}

export function sauvegarderAnnulationsRefusees(ids) {
  try {
    window.sessionStorage.setItem(
      CLE_ANNULATIONS_REFUSEES,
      JSON.stringify([...ids]),
    );
  } catch {
    /* Stockage de session indisponible : le refus reste en mémoire. */
  }
}

/** Identifiant d'idempotence stable pendant les retries. */
export function genererIdRequete() {
  if (globalThis.crypto?.randomUUID) {
    return globalThis.crypto.randomUUID();
  }

  return `req-${Date.now().toString(36)}-${Math.random()
    .toString(36)
    .slice(2, 10)}`;
}

/** Liste les commandes de la session courante. */
export async function chargerCommandesApi(token) {
  const liste = await get('/api/client/orders', { token });
  return Array.isArray(liste) ? liste.filter(estCommandeBruteValide) : [];
}

/**
 * Envoie une commande.
 * Le total n'est jamais transmis : le serveur le recalcule à partir du menu.
 */
export async function envoyerCommandeApi({
  token,
  articles,
  note = '',
  clientRequestId,
}) {
  const items = articles.map((article) => {
    const preferences = [];

    if (article.accompagnement) {
      preferences.push(`Accompagnement : ${article.accompagnement}`);
    }
    if (article.piment) {
      preferences.push(`Piment : ${article.piment}`);
    }

    const notes = [preferences.join(' · '), article.note]
      .filter(Boolean)
      .join(' — ')
      .slice(0, 200);

    return {
      dishId: article.id,
      optionIds: Array.isArray(article.optionIds) ? article.optionIds : [],
      quantity: article.quantite,
      notes: notes || null,
    };
  });

  const corps = {
    notes: note?.trim() ? note.trim().slice(0, 500) : null,
    items,
    clientRequestId,
  };

  return post('/api/client/orders', corps, { token });
}

/** Annule une commande encore en attente. */
export async function annulerCommandeApi(token, id) {
  return post(
    `/api/client/orders/${encodeURIComponent(id)}/cancel`,
    undefined,
    { token },
  );
}
