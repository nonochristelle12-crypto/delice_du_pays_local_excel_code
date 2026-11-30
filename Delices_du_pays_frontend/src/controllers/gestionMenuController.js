import { useState } from 'react';
import {
  CATEGORIES_MENU,
  FILTRES_STATUT,
  getMetriquesMenu,
  getPlatsFiltres,
  getPlatsMenu,
  messageTransition,
  statutSuivant,
} from '../models/gestionMenuModel';

/**
 * Contrôleur de l'espace Direction : catalogue du menu, recherche, filtres
 * de statut et de catégorie, et bascule de disponibilité d'un plat.
 * Aucun rendu ici.
 */
export function useGestionMenuController({ afficherToast }) {
  const [plats, setPlats] = useState(() => getPlatsMenu());
  const [recherche, setRecherche] = useState('');
  const [filtreStatut, setFiltreStatut] = useState('tous');
  const [filtreCategorie, setFiltreCategorie] = useState('tous');

  const platsFiltres = getPlatsFiltres(plats, {
    recherche,
    statut: filtreStatut,
    categorie: filtreCategorie,
  });
  const metriques = getMetriquesMenu(plats);

  function changerRecherche(valeur) {
    setRecherche(valeur);
  }

  function changerFiltreStatut(id) {
    if (!FILTRES_STATUT.some((filtre) => filtre.id === id)) return;
    setFiltreStatut(id);
  }

  function changerFiltreCategorie(id) {
    if (!CATEGORIES_MENU.some((categorie) => categorie.id === id)) return;
    setFiltreCategorie(id);
  }

  /** Fait passer un plat au statut suivant (valider, rupture, réactiver). */
  function changerStatutPlat(id) {
    const plat = plats.find((element) => element.id === id);
    if (!plat) return;

    const cible = statutSuivant(plat.statut);
    if (!cible) return;

    setPlats((courant) =>
      courant.map((element) =>
        element.id === id ? { ...element, statut: cible } : element,
      ),
    );
    afficherToast(`${plat.nom} — ${messageTransition(cible)}`);
  }

  function modifierPlat(id) {
    const plat = plats.find((element) => element.id === id);
    if (!plat) return;
    afficherToast(`Édition de « ${plat.nom} » bientôt disponible.`);
  }

  return {
    platsFiltres,
    metriques,
    recherche,
    filtreStatut,
    filtreCategorie,
    filtresStatut: FILTRES_STATUT,
    categoriesMenu: CATEGORIES_MENU,
    changerRecherche,
    changerFiltreStatut,
    changerFiltreCategorie,
    changerStatutPlat,
    modifierPlat,
  };
}
