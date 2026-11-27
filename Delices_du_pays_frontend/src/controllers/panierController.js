import { useEffect, useState } from 'react';
import {
  ACCOMPAGNEMENT_PAR_DEFAUT,
  PIMENT_PAR_DEFAUT,
  getAccompagnementById,
  getPimentById,
  getPlatById,
} from '../models/platModel';
import {
  ajouterLigne,
  ajouterQuantiteLigne,
  calculerTotalPanier,
  chargerPanier,
  compterArticles,
  quantitesParPlat,
  retirerDuPanier,
  retirerQuantiteLigne,
  sauvegarderPanier,
  supprimerLigne,
} from '../models/panierModel';
import {
  chargerOptions,
  getOptionsPlat,
  sauvegarderOptions,
} from '../models/optionsModel';

/**
 * Contrôleur du panier : lignes, préférences enregistrées, popup de
 * compléments et valeurs dérivées (total, quantités, articles de commande).
 */
export function usePanierController({ afficherToast }) {
  const [panier, setPanier] = useState(() => chargerPanier());
  const [optionsPlat, setOptionsPlat] = useState(() => chargerOptions());
  const [platComplementId, setPlatComplementId] = useState(null);
  const [quantiteComplement, setQuantiteComplement] = useState(1);
  const [accompagnementComplement, setAccompagnementComplement] = useState(
    ACCOMPAGNEMENT_PAR_DEFAUT,
  );
  const [pimentComplement, setPimentComplement] = useState(PIMENT_PAR_DEFAUT);
  const [optionsComplement, setOptionsComplement] = useState([]);
  const [noteComplement, setNoteComplement] = useState('');

  // Le panier et les préférences sont persistés à chaque évolution.
  useEffect(() => {
    sauvegarderPanier(panier);
  }, [panier]);

  useEffect(() => {
    sauvegarderOptions(optionsPlat);
  }, [optionsPlat]);

  const platComplement = platComplementId
    ? getPlatById(platComplementId)
    : null;
  const quantitesPanier = quantitesParPlat(panier);
  const totalPanier = calculerTotalPanier(panier);
  const nbArticles = compterArticles(panier);

  // Chaque ligne conserve sa propre variante : garniture, piment, options
  // et note. Le prix unitaire inclut les suppléments d'options, comme le
  // `unitPrice` renvoyé par le backend.
  const articlesCommande = panier
    .map((ligne) => {
      const plat = getPlatById(ligne.platId);
      if (!plat) return null;

      const estBoisson = plat.type === 'boisson';
      const optionIds = Array.isArray(ligne.optionIds) ? ligne.optionIds : [];
      const options = optionIds
        .map((id) => plat.options?.find((option) => option.id === id))
        .filter(Boolean)
        .map((option) => ({
          id: option.id,
          nom: option.nom,
          extraPrix: Number(option.extraPrix) || 0,
        }));
      const supplement = options.reduce(
        (total, option) => total + option.extraPrix,
        0,
      );
      const prixUnitaire = plat.prix + supplement;

      return {
        ligneId: ligne.id,
        id: plat.id,
        nom: plat.nom,
        image: plat.image,
        type: plat.type,
        prixUnitaire,
        quantite: ligne.quantite,
        total: prixUnitaire * ligne.quantite,
        accompagnement: estBoisson
          ? ''
          : (getAccompagnementById(ligne.accompagnement)?.libelle ?? ''),
        piment: estBoisson
          ? ''
          : (getPimentById(ligne.piment)?.libelle ?? ''),
        optionIds,
        options,
        note: ligne.note,
      };
    })
    .filter(Boolean);

  function ajouterAuPanier(ligne) {
    setPanier((courant) => ajouterLigne(courant, ligne));
  }

  function enregistrerOptions(idPlat, preferences) {
    setOptionsPlat((courant) => ({ ...courant, [idPlat]: preferences }));
  }

  function viderPanier() {
    setPanier([]);
  }

  /**
   * Retire les lignes dont le plat n'existe plus dans le catalogue courant.
   * Appelé après le chargement de la carte réelle : un panier de démonstration
   * (identifiants locaux) ne doit pas survivre au passage aux UUID du backend.
   */
  function purgerLignesInvalides() {
    setPanier((courant) =>
      courant.filter((ligne) => Boolean(getPlatById(ligne.platId))),
    );
  }

  function ouvrirComplements(idPlat) {
    const plat = getPlatById(idPlat);
    if (!plat) return;

    const options = getOptionsPlat(optionsPlat, idPlat);
    setPlatComplementId(idPlat);
    setAccompagnementComplement(options.accompagnement);
    setPimentComplement(options.piment);
    setOptionsComplement(options.optionIds);
    setNoteComplement(options.note);
    setQuantiteComplement(1);
  }

  function fermerComplements() {
    setPlatComplementId(null);
  }

  function changerAccompagnementComplement(id) {
    setAccompagnementComplement(id);
  }

  function changerPimentComplement(id) {
    setPimentComplement(id);
  }

  function basculerOptionComplement(id) {
    setOptionsComplement((courant) =>
      courant.includes(id)
        ? courant.filter((optionId) => optionId !== id)
        : [...courant, id],
    );
  }

  function changerNoteComplement(valeur) {
    setNoteComplement(valeur);
  }

  function incrementerQuantiteComplement() {
    setQuantiteComplement((quantite) => Math.min(99, quantite + 1));
  }

  function decrementerQuantiteComplement() {
    setQuantiteComplement((quantite) => Math.max(1, quantite - 1));
  }

  function ajouterPlatComplement() {
    if (!platComplement) return;

    const estBoisson = platComplement.type === 'boisson';
    const note = noteComplement.trim();
    const preferences = estBoisson
      ? { note, optionIds: optionsComplement }
      : {
          accompagnement: accompagnementComplement,
          piment: pimentComplement,
          note,
          optionIds: optionsComplement,
        };

    enregistrerOptions(platComplement.id, preferences);
    ajouterAuPanier({
      platId: platComplement.id,
      quantite: quantiteComplement,
      accompagnement: estBoisson ? null : accompagnementComplement,
      piment: estBoisson ? null : pimentComplement,
      optionIds: optionsComplement,
      note,
    });
    afficherToast(
      `${quantiteComplement} × ${platComplement.nom} ajouté${quantiteComplement > 1 ? 's' : ''} au panier`,
    );
    setPlatComplementId(null);
  }

  function retirerPlat(idPlat) {
    setPanier((courant) => retirerDuPanier(courant, idPlat, 1));
  }

  function incrementerPlatCommande(ligneId) {
    setPanier((courant) => ajouterQuantiteLigne(courant, ligneId, 1));
  }

  function retirerPlatCommande(ligneId) {
    setPanier((courant) => retirerQuantiteLigne(courant, ligneId, 1));
  }

  function supprimerPlatCommande(ligneId) {
    const ligne = panier.find((element) => element.id === ligneId);
    const plat = ligne ? getPlatById(ligne.platId) : null;

    setPanier((courant) => supprimerLigne(courant, ligneId));

    if (plat) {
      afficherToast(`${plat.nom} retiré de la commande`);
    }
  }

  return {
    panier,
    optionsPlat,
    platComplement,
    quantiteComplement,
    accompagnementComplement,
    pimentComplement,
    optionsComplement,
    noteComplement,
    quantitesPanier,
    totalPanier,
    nbArticles,
    articlesCommande,
    ajouterAuPanier,
    enregistrerOptions,
    viderPanier,
    purgerLignesInvalides,
    ouvrirComplements,
    fermerComplements,
    changerAccompagnementComplement,
    changerPimentComplement,
    basculerOptionComplement,
    changerNoteComplement,
    incrementerQuantiteComplement,
    decrementerQuantiteComplement,
    ajouterPlatComplement,
    retirerPlat,
    incrementerPlatCommande,
    retirerPlatCommande,
    supprimerPlatCommande,
  };
}
