import {
  ACCOMPAGNEMENT_PAR_DEFAUT,
  PIMENT_PAR_DEFAUT,
  getAccompagnementById,
  getPimentById,
  getPlatById,
} from './platModel';

export const CLE_OPTIONS = 'delices-options';

/**
 * Préférences enregistrées par plat : { [idPlat]: { accompagnement, piment, note } }.
 * Elles sont conservées pour le récapitulatif de commande.
 */
export function chargerOptions() {
  try {
    const brut = window.localStorage.getItem(CLE_OPTIONS);
    if (!brut) return {};

    const donnees = JSON.parse(brut);
    if (!donnees || typeof donnees !== 'object' || Array.isArray(donnees)) {
      return {};
    }

    return donnees;
  } catch {
    return {};
  }
}

export function sauvegarderOptions(options) {
  try {
    window.localStorage.setItem(CLE_OPTIONS, JSON.stringify(options));
  } catch {
    /* Stockage local indisponible : les préférences restent en mémoire. */
  }
}

/** Options d'un plat, complétées par les valeurs par défaut. */
export function getOptionsPlat(options, idPlat) {
  const enregistrees = options[idPlat] ?? {};
  const plat = getPlatById(idPlat);
  const optionIdsDisponibles = new Set(
    (plat?.options ?? []).map((option) => option.id),
  );

  return {
    accompagnement: getAccompagnementById(enregistrees.accompagnement)
      ? enregistrees.accompagnement
      : ACCOMPAGNEMENT_PAR_DEFAUT,
    piment: getPimentById(enregistrees.piment)
      ? enregistrees.piment
      : PIMENT_PAR_DEFAUT,
    note: typeof enregistrees.note === 'string' ? enregistrees.note : '',
    optionIds: Array.isArray(enregistrees.optionIds)
      ? enregistrees.optionIds.filter((id) => optionIdsDisponibles.has(id))
      : [],
  };
}
