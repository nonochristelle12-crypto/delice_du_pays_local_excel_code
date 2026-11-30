import { useEffect, useState } from 'react';
import {
  ACCOMPAGNEMENTS_DISPONIBLES,
  CATEGORIES_CREATION,
  CHAMPS_INITIAUX,
  OPTIONS_SERVICE,
  decorerPlatRecent,
  formaterPrixSaisie,
  getAccompagnementsPersonnalises,
  getAccompagnementsPreselectionnes,
  getPlatsRecents,
  messageRupture,
  statutApresRupture,
} from '../models/creationPlatModel';

const DUREE_CONFIRMATION = 4000;

/**
 * Contrôleur de la fiche technique culinaire (espace Direction) : saisie des
 * champs, accompagnements (livrés ou personnalisés), options de service,
 * aperçu temps réel, soumission et suivi des plats récents. Aucun rendu ici.
 */
export function useCreationPlatController({ afficherToast }) {
  const [champs, setChamps] = useState(() => ({ ...CHAMPS_INITIAUX }));
  const [photo, setPhoto] = useState(null);
  const [accompagnements, setAccompagnements] = useState(() =>
    getAccompagnementsPreselectionnes(),
  );
  const [accompagnementsPersonnalises, setAccompagnementsPersonnalises] =
    useState(() => getAccompagnementsPersonnalises());
  const [options, setOptions] = useState(() => ({ piment: true, signature: true }));
  const [panneauAccompagnement, setPanneauAccompagnement] = useState(false);
  const [nouvelAccompagnement, setNouvelAccompagnement] = useState('');
  const [nouveauPrixAccompagnement, setNouveauPrixAccompagnement] = useState('');
  const [confirmation, setConfirmation] = useState(null);
  const [erreur, setErreur] = useState(null);
  const [platsRecents, setPlatsRecents] = useState(() => getPlatsRecents());

  useEffect(() => {
    if (!confirmation) return undefined;
    const minuteur = window.setTimeout(
      () => setConfirmation(null),
      DUREE_CONFIRMATION,
    );
    return () => window.clearTimeout(minuteur);
  }, [confirmation]);

  const nomsPersonnalises = accompagnementsPersonnalises.map((item) => item.nom);
  const tousAccompagnements = [...accompagnements, ...nomsPersonnalises];
  const apercu = {
    nom: champs.nom.trim() || 'Nom du plat',
    prix: formaterPrixSaisie(champs.prix) || '0',
    description: champs.description.trim() || 'Description du plat...',
    temps: champs.temps.trim() || '15 min',
    signature: Boolean(options.signature),
    accompagnements: tousAccompagnements.length
      ? tousAccompagnements.join(', ')
      : null,
    photo,
  };

  const platsRecentsDecores = platsRecents.map(decorerPlatRecent);

  function changerChamp(nomChamp, valeur) {
    setChamps((courant) => ({ ...courant, [nomChamp]: valeur }));
  }

  function changerPrix(valeur) {
    changerChamp('prix', formaterPrixSaisie(valeur));
  }

  function changerPhoto(fichier) {
    if (!fichier) return;
    const lecteur = new FileReader();
    lecteur.onload = () => {
      if (typeof lecteur.result === 'string') setPhoto(lecteur.result);
    };
    lecteur.readAsDataURL(fichier);
  }

  function basculerAccompagnement(nom) {
    setAccompagnements((courant) =>
      courant.includes(nom)
        ? courant.filter((element) => element !== nom)
        : [...courant, nom],
    );
  }

  function basculerOption(id) {
    setOptions((courant) => ({ ...courant, [id]: !courant[id] }));
  }

  function ouvrirPanneauAccompagnement() {
    setPanneauAccompagnement(true);
  }

  function annulerPanneauAccompagnement() {
    setPanneauAccompagnement(false);
    setNouvelAccompagnement('');
    setNouveauPrixAccompagnement('');
  }

  function changerNouvelAccompagnement(valeur) {
    setNouvelAccompagnement(valeur);
  }

  function changerNouveauPrix(valeur) {
    setNouveauPrixAccompagnement(formaterPrixSaisie(valeur));
  }

  function ajouterAccompagnementPersonnalise() {
    const nom = nouvelAccompagnement.trim();
    if (!nom) {
      afficherToast("Saisissez le nom de l'accompagnement à créer.");
      return;
    }

    setAccompagnementsPersonnalises((courant) => [
      ...courant,
      { id: `perso-${Date.now()}`, nom, prix: nouveauPrixAccompagnement, nouveau: true },
    ]);
    setNouvelAccompagnement('');
    setNouveauPrixAccompagnement('');
    setPanneauAccompagnement(false);
    afficherToast(`« ${nom} » ajouté aux accompagnements du plat.`);
  }

  function retirerAccompagnementPersonnalise(id) {
    setAccompagnementsPersonnalises((courant) =>
      courant.filter((element) => element.id !== id),
    );
  }

  function soumettre() {
    const nom = champs.nom.trim();
    if (!nom) {
      setErreur('Le nom du plat est obligatoire.');
      afficherToast('Renseignez le nom du plat avant de soumettre.');
      return;
    }

    setErreur(null);
    setConfirmation(`« ${nom} » transmis au gérant pour validation.`);
    afficherToast(`${nom} — proposition transmise au gérant.`);
  }

  function enregistrerBrouillon() {
    const nom = champs.nom.trim() || 'Nouveau plat';
    afficherToast(`${nom} — fiche enregistrée en brouillon.`);
  }

  function basculerRuptureRecent(id) {
    const plat = platsRecents.find((element) => element.id === id);
    if (!plat) return;

    const cible = statutApresRupture(plat.statut);
    setPlatsRecents((courant) =>
      courant.map((element) =>
        element.id === id ? { ...element, statut: cible } : element,
      ),
    );
    afficherToast(`${plat.nom} — ${messageRupture(cible)}`);
  }

  function modifierPlatRecent(id) {
    const plat = platsRecents.find((element) => element.id === id);
    if (!plat) return;
    afficherToast(`Édition de « ${plat.nom} » bientôt disponible.`);
  }

  return {
    champs,
    photo,
    accompagnements,
    accompagnementsPersonnalises,
    accompagnementsDisponibles: ACCOMPAGNEMENTS_DISPONIBLES,
    categories: CATEGORIES_CREATION,
    options,
    optionsService: OPTIONS_SERVICE,
    panneauAccompagnement,
    nouvelAccompagnement,
    nouveauPrixAccompagnement,
    apercu,
    confirmation,
    erreur,
    platsRecents: platsRecentsDecores,
    changerChamp,
    changerPrix,
    changerPhoto,
    basculerAccompagnement,
    basculerOption,
    ouvrirPanneauAccompagnement,
    annulerPanneauAccompagnement,
    changerNouvelAccompagnement,
    changerNouveauPrix,
    ajouterAccompagnementPersonnalise,
    retirerAccompagnementPersonnalise,
    soumettre,
    enregistrerBrouillon,
    basculerRuptureRecent,
    modifierPlatRecent,
  };
}
