import {
  ACCOMPAGNEMENT_PAR_DEFAUT,
  PIMENT_PAR_DEFAUT,
  getAccompagnementById,
  getPimentById,
  getPlatById,
} from './platModel';

export const CLE_PANIER = 'delices-panier';

let compteurLigne = 0;

function genererIdLigne() {
  compteurLigne += 1;
  return `ligne-${Date.now().toString(36)}-${compteurLigne}-${Math.random()
    .toString(36)
    .slice(2, 6)}`;
}

/**
 * Ne conserve que les options réellement proposées par le plat courant.
 * L'API valide aussi les identifiants : une option supprimée du menu ne doit
 * jamais être renvoyée dans une commande.
 */
export function optionsValides(plat, optionIds) {
  if (!Array.isArray(optionIds)) return [];

  const disponibles = new Set((plat?.options ?? []).map((option) => option.id));
  return [...new Set(optionIds)].filter((id) => disponibles.has(id));
}

/** Somme des suppléments des options sélectionnées. */
export function extraOptions(plat, optionIds) {
  const ids = new Set(optionsValides(plat, optionIds));

  return (plat?.options ?? []).reduce(
    (total, option) =>
      ids.has(option.id) ? total + (Number(option.extraPrix) || 0) : total,
    0,
  );
}

/**
 * Normalise une ligne de commande. Une variante = plat + accompagnement +
 * piment + options + note : deux Ndolé aux garnitures différentes restent
 * deux lignes.
 */
function normaliserLigne(ligne) {
  if (!ligne || typeof ligne !== 'object') return null;

  const plat = getPlatById(ligne.platId);
  const quantite = Number(ligne.quantite);
  if (!plat || !Number.isInteger(quantite) || quantite <= 0) return null;

  const estBoisson = plat.type === 'boisson';
  const id = typeof ligne.id === 'string' && ligne.id ? ligne.id : genererIdLigne();
  const accompagnement = estBoisson
    ? null
    : getAccompagnementById(ligne.accompagnement)
      ? ligne.accompagnement
      : ACCOMPAGNEMENT_PAR_DEFAUT;
  const piment = estBoisson
    ? null
    : getPimentById(ligne.piment)
      ? ligne.piment
      : PIMENT_PAR_DEFAUT;

  return {
    id,
    platId: plat.id,
    quantite,
    accompagnement,
    piment,
    optionIds: optionsValides(plat, ligne.optionIds),
    note: typeof ligne.note === 'string' ? ligne.note.trim() : '',
  };
}

function signatureLigne(ligne) {
  return [
    ligne.platId,
    ligne.accompagnement ?? '',
    ligne.piment ?? '',
    [...(ligne.optionIds ?? [])].sort().join(','),
    ligne.note ?? '',
  ].join('|');
}

/**
 * Panier persisté dans le navigateur : tableau de lignes.
 * L'ancien format { [idPlat]: quantite } est migré avec les options par défaut.
 */
export function chargerPanier() {
  try {
    const brut = window.localStorage.getItem(CLE_PANIER);
    if (!brut) return [];

    const donnees = JSON.parse(brut);

    if (Array.isArray(donnees)) {
      return donnees.map(normaliserLigne).filter(Boolean);
    }

    if (donnees && typeof donnees === 'object') {
      return Object.entries(donnees).flatMap(([platId, quantite]) => {
        const ligne = normaliserLigne({ platId, quantite });
        return ligne ? [ligne] : [];
      });
    }

    return [];
  } catch {
    return [];
  }
}

export function sauvegarderPanier(panier) {
  try {
    window.localStorage.setItem(CLE_PANIER, JSON.stringify(panier));
  } catch {
    /* Stockage local indisponible : le panier reste en mémoire. */
  }
}

/**
 * Ajoute une variante au panier. Si une ligne identique existe déjà
 * (même plat et mêmes préférences), seule sa quantité augmente.
 */
export function ajouterLigne(panier, infos) {
  const ligne = normaliserLigne(infos);
  if (!ligne) return panier;

  const signature = signatureLigne(ligne);
  const index = panier.findIndex(
    (existante) => signatureLigne(existante) === signature,
  );

  if (index === -1) return [...panier, ligne];

  return panier.map((existante, position) =>
    position === index
      ? { ...existante, quantite: existante.quantite + ligne.quantite }
      : existante,
  );
}

export function ajouterQuantiteLigne(panier, ligneId, quantite = 1) {
  return panier.map((ligne) =>
    ligne.id === ligneId
      ? { ...ligne, quantite: ligne.quantite + quantite }
      : ligne,
  );
}

export function retirerQuantiteLigne(panier, ligneId, quantite = 1) {
  return panier
    .map((ligne) =>
      ligne.id === ligneId
        ? { ...ligne, quantite: ligne.quantite - quantite }
        : ligne,
    )
    .filter((ligne) => ligne.quantite > 0);
}

/** Retire une portion de la dernière variante ajoutée pour ce plat. */
export function retirerDuPanier(panier, platId, quantite = 1) {
  for (let index = panier.length - 1; index >= 0; index -= 1) {
    if (panier[index].platId === platId) {
      return retirerQuantiteLigne(panier, panier[index].id, quantite);
    }
  }

  return panier;
}

export function supprimerLigne(panier, ligneId) {
  return panier.filter((ligne) => ligne.id !== ligneId);
}

export function compterArticles(panier) {
  return panier.reduce((total, ligne) => total + ligne.quantite, 0);
}

/** Quantité totale par plat, pour les compteurs de la carte. */
export function quantitesParPlat(panier) {
  return panier.reduce((quantites, ligne) => {
    quantites[ligne.platId] = (quantites[ligne.platId] ?? 0) + ligne.quantite;
    return quantites;
  }, {});
}

export function quantiteDansPanier(panier, platId) {
  return panier.reduce(
    (total, ligne) => (ligne.platId === platId ? total + ligne.quantite : total),
    0,
  );
}

/**
 * Total en FCFA, calculé à partir des prix du modèle de plats et des
 * suppléments d'options. Le backend recalcule ce total de son côté ; les deux
 * calculs doivent rester alignés pour éviter un écart à l'écran.
 */
export function calculerTotalPanier(panier) {
  return panier.reduce((total, ligne) => {
    const plat = getPlatById(ligne.platId);
    if (!plat) return total;

    const prixUnitaire = plat.prix + extraOptions(plat, ligne.optionIds);
    return total + prixUnitaire * ligne.quantite;
  }, 0);
}
