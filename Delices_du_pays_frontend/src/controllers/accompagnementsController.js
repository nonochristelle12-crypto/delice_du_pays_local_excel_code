import { useState } from 'react';
import {
  CATEGORIES_ACCOMPAGNEMENTS,
  CATEGORIES_CREATION,
  FILTRES_PRIX,
  FILTRES_STOCK,
  PLATS_COMPATIBLES,
  creerAccompagnement,
  getAccompagnements,
  getAccompagnementsFiltres,
  getMetriquesAccompagnements,
  messageDisponibilite,
} from '../models/accompagnementsModel';

/** Formulaire de création rapide à l'état neutre. */
const FORMULAIRE_VIDE = Object.freeze({
  nom: '',
  categorie: 'feculents',
  mode: 'inclus',
  montant: '',
  plats: [],
  disponible: true,
});

/**
 * Contrôleur de la gestion des accompagnements & suppléments : catalogue,
 * recherche, filtres (catégorie, tarif, disponibilité), bascule de rupture
 * et création rapide d'une fiche. Aucun rendu ici.
 */
export function useAccompagnementsController({ afficherToast }) {
  const [items, setItems] = useState(() => getAccompagnements());
  const [recherche, setRecherche] = useState('');
  const [filtreCategorie, setFiltreCategorie] = useState('tous');
  const [filtrePrix, setFiltrePrix] = useState('tous');
  const [filtreStock, setFiltreStock] = useState('tous');
  const [formulaire, setFormulaire] = useState({ ...FORMULAIRE_VIDE });

  const itemsFiltres = getAccompagnementsFiltres(items, {
    recherche,
    categorie: filtreCategorie,
    prix: filtrePrix,
    stock: filtreStock,
  });
  const metriques = getMetriquesAccompagnements(items);

  function changerRecherche(valeur) {
    setRecherche(valeur);
  }

  function changerFiltreCategorie(id) {
    if (!CATEGORIES_ACCOMPAGNEMENTS.some((categorie) => categorie.id === id)) {
      return;
    }
    setFiltreCategorie(id);
  }

  function changerFiltrePrix(id) {
    if (!FILTRES_PRIX.some((filtre) => filtre.id === id)) return;
    setFiltrePrix(id);
  }

  function changerFiltreStock(id) {
    if (!FILTRES_STOCK.some((filtre) => filtre.id === id)) return;
    setFiltreStock(id);
  }

  /** Bascule la disponibilité d'un accompagnement (rupture / réactivation). */
  function basculerRupture(id) {
    const item = items.find((element) => element.id === id);
    if (!item) return;

    const cible = item.statut === 'epuise' ? 'disponible' : 'epuise';
    setItems((courant) =>
      courant.map((element) =>
        element.id === id ? { ...element, statut: cible } : element,
      ),
    );
    afficherToast(`${item.nom} — ${messageDisponibilite(cible)}`);
  }

  function modifierAccompagnement(id) {
    const item = items.find((element) => element.id === id);
    if (!item) return;
    afficherToast(`Édition de « ${item.nom} » bientôt disponible.`);
  }

  function changerChampCreation(champ, valeur) {
    setFormulaire((courant) => ({ ...courant, [champ]: valeur }));
  }

  function basculerPlatCompatible(plat) {
    setFormulaire((courant) => ({
      ...courant,
      plats: courant.plats.includes(plat)
        ? courant.plats.filter((element) => element !== plat)
        : [...courant.plats, plat],
    }));
  }

  function basculerDisponible() {
    setFormulaire((courant) => ({
      ...courant,
      disponible: !courant.disponible,
    }));
  }

  function enregistrerAccompagnement() {
    if (!formulaire.nom.trim()) {
      afficherToast('Renseignez le nom de l’accompagnement ou de la sauce.');
      return;
    }

    const nouvel = creerAccompagnement(formulaire);
    setItems((courant) => [nouvel, ...courant]);
    setFormulaire({ ...FORMULAIRE_VIDE });
    afficherToast(`« ${nouvel.nom} » enregistré dans le catalogue.`);
  }

  function annulerCreation() {
    setFormulaire({ ...FORMULAIRE_VIDE });
    afficherToast('Création annulée.');
  }

  function exporterCarte() {
    afficherToast('Export de la carte accompagnements (.PDF) simulé.');
  }

  return {
    itemsFiltres,
    metriques,
    recherche,
    filtreCategorie,
    filtrePrix,
    filtreStock,
    categories: CATEGORIES_ACCOMPAGNEMENTS,
    filtresPrix: FILTRES_PRIX,
    filtresStock: FILTRES_STOCK,
    categoriesCreation: CATEGORIES_CREATION,
    platsCompatibles: PLATS_COMPATIBLES,
    formulaire,
    changerRecherche,
    changerFiltreCategorie,
    changerFiltrePrix,
    changerFiltreStock,
    basculerRupture,
    modifierAccompagnement,
    changerChampCreation,
    basculerPlatCompatible,
    basculerDisponible,
    enregistrerAccompagnement,
    annulerCreation,
    exporterCarte,
  };
}
