import { useEffect, useState } from 'react';
import {
  ACCOMPAGNEMENT_PAR_DEFAUT,
  PIMENT_PAR_DEFAUT,
  filtrerPlats,
  formatPrix,
  getPlatById,
} from '../models/platModel';
import { getOptionsPlat } from '../models/optionsModel';
import { chargerFavoris, sauvegarderFavoris } from '../models/favorisModel';
import { ECRANS } from './ecrans';

/**
 * Contrôleur du menu et de la fiche plat : filtres, préférences de la fiche,
 * favoris et partage. La navigation est fournie par le contrôleur applicatif.
 */
export function useMenuController({
  ecran,
  naviguer,
  optionsPlat,
  enregistrerOptions,
  ajouterAuPanier,
  afficherToast,
}) {
  const [groupeMenu, setGroupeMenu] = useState('plats');
  const [categorieMenu, setCategorieMenu] = useState('tous');
  const [affichageMenu, setAffichageMenu] = useState('compact');
  const [platOuvertId, setPlatOuvertId] = useState(null);
  const [ecranRetourPlat, setEcranRetourPlat] = useState(ECRANS.MENU);
  const [quantiteDetail, setQuantiteDetail] = useState(1);
  const [accompagnement, setAccompagnement] = useState(
    ACCOMPAGNEMENT_PAR_DEFAUT,
  );
  const [piment, setPiment] = useState(PIMENT_PAR_DEFAUT);
  const [optionsDetail, setOptionsDetail] = useState([]);
  const [noteChef, setNoteChef] = useState('');
  const [favoris, setFavoris] = useState(() => chargerFavoris());

  useEffect(() => {
    sauvegarderFavoris(favoris);
  }, [favoris]);

  const platOuvert = platOuvertId ? getPlatById(platOuvertId) : null;
  const platFavori = platOuvert ? favoris.includes(platOuvert.id) : false;
  const platsMenu = filtrerPlats(groupeMenu, categorieMenu);

  function changerGroupeMenu(idGroupe) {
    setGroupeMenu(idGroupe);
    setCategorieMenu('tous');
  }

  function changerCategorieMenu(idCategorie) {
    setCategorieMenu(idCategorie);
  }

  function changerAffichageMenu(mode) {
    setAffichageMenu(mode);
  }

  function ouvrirPlat(idPlat) {
    const plat = getPlatById(idPlat);
    if (!plat) return;

    const options = getOptionsPlat(optionsPlat, idPlat);
    setPlatOuvertId(idPlat);
    setEcranRetourPlat(
      ecran === ECRANS.ACCUEIL ? ECRANS.ACCUEIL : ECRANS.MENU,
    );
    setAccompagnement(options.accompagnement);
    setPiment(options.piment);
    setOptionsDetail(options.optionIds);
    setNoteChef(options.note);
    setQuantiteDetail(1);
    naviguer(ECRANS.PLAT);
    window.scrollTo({ top: 0 });
  }

  function fermerPlat() {
    naviguer(ecranRetourPlat);
    setPlatOuvertId(null);
    window.scrollTo({ top: 0 });
  }

  function changerAccompagnement(id) {
    setAccompagnement(id);
  }

  function changerPiment(id) {
    setPiment(id);
  }

  function basculerOptionDetail(id) {
    setOptionsDetail((courant) =>
      courant.includes(id)
        ? courant.filter((optionId) => optionId !== id)
        : [...courant, id],
    );
  }

  function changerNote(valeur) {
    setNoteChef(valeur);
  }

  function incrementerQuantiteDetail() {
    setQuantiteDetail((quantite) => Math.min(99, quantite + 1));
  }

  function decrementerQuantiteDetail() {
    setQuantiteDetail((quantite) => Math.max(1, quantite - 1));
  }

  function ajouterPlatDetail() {
    if (!platOuvert) return;

    const note = noteChef.trim();
    const preferences =
      platOuvert.type === 'boisson'
        ? { note, optionIds: optionsDetail }
        : { accompagnement, piment, note, optionIds: optionsDetail };

    enregistrerOptions(platOuvert.id, preferences);
    ajouterAuPanier({
      platId: platOuvert.id,
      quantite: quantiteDetail,
      accompagnement: platOuvert.type === 'boisson' ? null : accompagnement,
      piment: platOuvert.type === 'boisson' ? null : piment,
      optionIds: optionsDetail,
      note,
    });
    afficherToast(
      `${quantiteDetail} × ${platOuvert.nom} ajouté${quantiteDetail > 1 ? 's' : ''} au panier`,
    );
  }

  async function partagerPlat() {
    if (!platOuvert) return;

    const texte = `${platOuvert.nom} — ${formatPrix(platOuvert.prix)} FCFA · Les Délices du Pays`;

    try {
      if (navigator.share) {
        await navigator.share({ title: 'Les Délices du Pays', text: texte });
        return;
      }

      await navigator.clipboard.writeText(texte);
      afficherToast('Les détails du plat ont été copiés');
    } catch (erreur) {
      if (erreur?.name !== 'AbortError') {
        afficherToast('Le partage est indisponible sur cet appareil');
      }
    }
  }

  function basculerFavori() {
    if (!platOuvert) return;

    const dejaFavori = favoris.includes(platOuvert.id);
    setFavoris((courant) =>
      dejaFavori
        ? courant.filter((id) => id !== platOuvert.id)
        : [...courant, platOuvert.id],
    );
    afficherToast(
      dejaFavori ? 'Retiré de vos favoris' : 'Ajouté à vos favoris',
    );
  }

  return {
    groupeMenu,
    categorieMenu,
    affichageMenu,
    platsMenu,
    platOuvert,
    platFavori,
    ecranRetourPlat,
    quantiteDetail,
    accompagnement,
    piment,
    optionsDetail,
    noteChef,
    changerGroupeMenu,
    changerCategorieMenu,
    changerAffichageMenu,
    ouvrirPlat,
    fermerPlat,
    changerAccompagnement,
    changerPiment,
    basculerOptionDetail,
    changerNote,
    incrementerQuantiteDetail,
    decrementerQuantiteDetail,
    ajouterPlatDetail,
    partagerPlat,
    basculerFavori,
  };
}
