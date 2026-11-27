import { useCallback, useEffect, useRef, useState } from 'react';
import {
  CITATION_SERVICE,
  MOTIFS_REFUS,
  MOYENS_PAIEMENT,
  ONGLETS_SERVICE,
  STATUTS_SERVICE,
  adapterAppelApi,
  calculerTotalCommande,
  compterArticlesCommande,
  getCommandesService,
  getEncaissementService,
  getEncaissementsService,
  getMontantsRapides,
  getMotifRefusById,
  getPrioritesService,
  getSyntheseService,
} from '../models/serviceModel';
import {
  acquitterAppelStaffApi,
  listerAppelsStaffApi,
} from '../models/appelModel';

function avecTotaux(commande) {
  if (!commande) return null;

  return {
    ...commande,
    total: calculerTotalCommande(commande.articles),
    nbArticles: compterArticlesCommande(commande.articles),
  };
}

/**
 * Contrôleur de l'espace service : onglet actif, appels, commandes,
 * ajustements et encaissements. Aucun rendu ici.
 *
 * Les appels serveur sont réels : chargés depuis `GET /api/staff/calls` dès
 * qu'un serveur est connecté, puis rafraîchis toutes les 5 s. Plus besoin de
 * recharger la page pour voir un nouvel appel.
 */
export function useServiceController({ afficherToast, sessionPersonnel }) {
  const [ongletService, setOngletService] = useState('plan');
  const [sousEcranService, setSousEcranService] = useState(null);
  const [appels, setAppels] = useState([]);
  const [priorites, setPriorites] = useState(() => getPrioritesService());
  const [commandes, setCommandes] = useState(() => getCommandesService());
  const [commandeActiveId, setCommandeActiveId] = useState(
    () =>
      commandes.find((commande) => commande.statut === 'a_valider')?.id ??
      null,
  );
  const [presenceParCommande, setPresenceParCommande] = useState(() =>
    Object.fromEntries(
      commandes.map((commande) => [commande.id, true]),
    ),
  );
  const [modeAjustement, setModeAjustement] = useState('ajuster');
  const [motifRefus, setMotifRefus] = useState('');
  const [detailsRefus, setDetailsRefus] = useState('');
  const [tablesEncaissement, setTablesEncaissement] = useState(() =>
    getEncaissementsService(),
  );
  const [encaissementActifId, setEncaissementActifId] = useState(
    () => tablesEncaissement[0]?.id ?? null,
  );
  const [moyenPaiement, setMoyenPaiement] = useState('especes');
  const [montantRecu, setMontantRecu] = useState('');
  const [detailEncaissement, setDetailEncaissement] = useState(false);

  const tokenPersonnel = sessionPersonnel?.token ?? '';
  const estServeur = sessionPersonnel?.role === 'serveur';
  const chargementAppelsRef = useRef(false);
  const erreurAppelsSignaleeRef = useRef(false);

  const chargerAppels = useCallback(
    async (signal) => {
      if (!estServeur || !tokenPersonnel || chargementAppelsRef.current) {
        return;
      }

      chargementAppelsRef.current = true;
      try {
        const appelsApi = await listerAppelsStaffApi(tokenPersonnel, {
          signal,
        });
        const maintenant = Date.now();
        setAppels(
          (appelsApi ?? []).map((appel) => adapterAppelApi(appel, maintenant)),
        );
        erreurAppelsSignaleeRef.current = false;
      } catch (erreur) {
        if (erreur?.name === 'AbortError') return;
        if (!erreurAppelsSignaleeRef.current) {
          erreurAppelsSignaleeRef.current = true;
          afficherToast(
            erreur?.message ?? 'Impossible de charger les appels serveur.',
          );
        }
      } finally {
        chargementAppelsRef.current = false;
      }
    },
    [afficherToast, estServeur, tokenPersonnel],
  );

  useEffect(() => {
    if (!estServeur || !tokenPersonnel) {
      setAppels([]);
      return undefined;
    }

    const controleur = new AbortController();
    chargerAppels(controleur.signal);
    const minuterie = window.setInterval(
      () => chargerAppels(controleur.signal),
      5000,
    );

    return () => {
      window.clearInterval(minuterie);
      controleur.abort();
    };
  }, [chargerAppels, estServeur, tokenPersonnel]);

  const syntheseService = getSyntheseService(appels, priorites);
  const appelService = appels[0] ?? null;
  const commandesAValider = commandes
    .filter((commande) => commande.statut === 'a_valider')
    .map(avecTotaux);
  const commandeActive =
    commandes.find((commande) => commande.id === commandeActiveId) ?? null;
  const commandeService = avecTotaux(commandeActive);
  const presenceConfirmee = commandeActiveId
    ? presenceParCommande[commandeActiveId] ?? true
    : true;
  const encaissementActif =
    tablesEncaissement.find(
      (encaissement) => encaissement.id === encaissementActifId,
    ) ?? null;
  const encaissementService = encaissementActif
    ? getEncaissementService(encaissementActif.id, tablesEncaissement)
    : null;
  const commandeEncaissement = avecTotaux(
    encaissementActif
      ? {
          id: encaissementActif.id,
          numero: encaissementActif.numero,
          convives: encaissementActif.convives,
          articles: commandes
            .filter((commande) =>
              encaissementActif.commandes?.includes(commande.id),
            )
            .flatMap((commande) => commande.articles),
          note: `#2026-${encaissementActif.numero}`,
          statut: 'servie',
        }
      : null,
  );
  const montantsRapides = encaissementService
    ? getMontantsRapides(encaissementService.total)
    : [];

  function reinitialiserPaiement() {
    setMoyenPaiement('especes');
    setMontantRecu('');
    setDetailEncaissement(false);
  }

  function prochaineCommandeAValider(idExclu) {
    return (
      commandes.find(
        (element) =>
          element.id !== idExclu && element.statut === 'a_valider',
      ) ?? null
    );
  }

  function changerOngletService(id) {
    if (!ONGLETS_SERVICE.some((onglet) => onglet.id === id)) return;

    setOngletService(id);
    setSousEcranService(null);

    if (id === 'commandes') {
      const active = commandes.find(
        (commande) => commande.id === commandeActiveId,
      );

      if (!active || active.statut !== 'a_valider') {
        const premiere = commandes.find(
          (commande) => commande.statut === 'a_valider',
        );
        setCommandeActiveId(premiere?.id ?? commandeActiveId);
      }
    }

    if (id === 'encaissements') {
      const cible =
        tablesEncaissement.find(
          (encaissement) => encaissement.id === encaissementActifId,
        ) ??
        tablesEncaissement[0] ??
        null;

      setEncaissementActifId(cible?.id ?? null);
      reinitialiserPaiement();
    }

    window.scrollTo({ top: 0 });
  }

  function ouvrirAppels() {
    setSousEcranService('appels');
    window.scrollTo({ top: 0 });
  }

  function fermerSousEcran() {
    setSousEcranService(null);
    window.scrollTo({ top: 0 });
  }

  async function repondreAppel(id) {
    const appel = appels.find((element) => element.id === id);
    if (!appel) return;

    if (!estServeur || !tokenPersonnel) {
      setAppels((courant) => courant.filter((element) => element.id !== id));
      afficherToast(`Table ${appel.numero} — appel traité.`);
      return;
    }

    try {
      await acquitterAppelStaffApi(id, tokenPersonnel);
      setAppels((courant) => courant.filter((element) => element.id !== id));
      afficherToast(`Table ${appel.numero} — appel traité.`);
    } catch (erreur) {
      if (erreur?.statut === 409) {
        setAppels((courant) => courant.filter((element) => element.id !== id));
        afficherToast(`Table ${appel.numero} — appel déjà traité.`);
        return;
      }

      afficherToast(
        erreur?.message ?? "L'appel n'a pas pu être acquitté.",
      );
    }
  }

  function selectionnerCommande(id) {
    if (!commandes.some((commande) => commande.id === id)) return;

    setCommandeActiveId(id);
    window.scrollTo({ top: 0 });
  }

  function verifierTable(numero) {
    const cible = commandes.find(
      (commande) =>
        commande.numero === numero && commande.statut === 'a_valider',
    );

    if (!cible) {
      afficherToast(`Table ${numero} — aucune commande à vérifier.`);
      return;
    }

    setCommandeActiveId(cible.id);
    setOngletService('commandes');
    setSousEcranService(null);
    window.scrollTo({ top: 0 });
  }

  function selectionnerTableEncaissement(id) {
    if (!tablesEncaissement.some((e) => e.id === id)) return;
    setEncaissementActifId(id);
    reinitialiserPaiement();
    window.scrollTo({ top: 0 });
  }

  function encaisserTable(numero) {
    const cible = tablesEncaissement.find(
      (encaissement) => encaissement.numero === numero,
    );

    if (!cible) {
      afficherToast(`Table ${numero} — aucune addition à encaisser.`);
      return;
    }

    setOngletService('encaissements');
    setSousEcranService(null);
    setEncaissementActifId(cible.id);
    reinitialiserPaiement();
    window.scrollTo({ top: 0 });
  }

  function basculerPresence() {
    if (!commandeActiveId) return;

    setPresenceParCommande((courant) => ({
      ...courant,
      [commandeActiveId]: !(courant[commandeActiveId] ?? true),
    }));
  }

  function envoyerEnCuisine() {
    if (!commandeService) return;

    if (!presenceConfirmee) {
      afficherToast("Veuillez confirmer l'installation des convives.");
      return;
    }

    if (
      commandeService.statut === 'envoyee' ||
      commandeService.statut === 'ajustee'
    ) {
      return;
    }

    const suivante = prochaineCommandeAValider(commandeService.id);

    setCommandes((courant) =>
      courant.map((commande) =>
        commande.id === commandeService.id
          ? { ...commande, statut: 'envoyee' }
          : commande,
      ),
    );
    setPriorites((courant) =>
      courant.map((priorite) =>
        priorite.numero === commandeService.numero
          ? {
              ...priorite,
              statut: STATUTS_SERVICE.EN_CUISINE,
              badge: 'En cuisine',
              detail: 'Ticket transmis au chef',
              icone: 'soup_kitchen',
              action: null,
            }
          : priorite,
      ),
    );
    afficherToast(
      `Commande ${commandeService.id} — Table ${commandeService.numero} transmise au Chef.`,
    );

    if (suivante) {
      setCommandeActiveId(suivante.id);
      window.scrollTo({ top: 0 });
    }
  }

  /**
   * Cas « aucun convive » : le serveur constate la table vide et supprime
   * la commande de la file, puis libère la table du plan de salle.
   */
  function supprimerCommandeSansClient() {
    if (!commandeService) return;

    if (presenceConfirmee) {
      afficherToast(
        "Confirmez d'abord l'absence de convives pour supprimer la commande.",
      );
      return;
    }

    const suivante = prochaineCommandeAValider(commandeService.id);

    setCommandes((courant) =>
      courant.filter((commande) => commande.id !== commandeService.id),
    );
    setPriorites((courant) =>
      courant.filter(
        (priorite) => priorite.numero !== commandeService.numero,
      ),
    );
    afficherToast(
      `Commande ${commandeService.id} supprimée — Table ${commandeService.numero} sans convives, table libérée.`,
    );

    if (suivante) {
      setCommandeActiveId(suivante.id);
      window.scrollTo({ top: 0 });
    } else {
      setSousEcranService(null);
      setOngletService('plan');
      window.scrollTo({ top: 0 });
    }
  }

  function ouvrirAjustement() {
    if (!commandeService || commandeService.statut !== 'a_valider') return;

    setSousEcranService('ajustement');
    setModeAjustement('ajuster');
    setMotifRefus('');
    setDetailsRefus('');
    window.scrollTo({ top: 0 });
  }

  function changerModeAjustement(mode) {
    if (mode !== 'ajuster' && mode !== 'refuser') return;
    setModeAjustement(mode);
  }

  function choisirMotifRefus(id) {
    const motif = getMotifRefusById(id);
    setMotifRefus(id);
    if (motif) setDetailsRefus(motif.details);
  }

  function changerDetailsRefus(valeur) {
    setDetailsRefus(valeur);
  }

  function modifierArticles(transformeur) {
    if (!commandeActiveId) return;

    setCommandes((courant) =>
      courant.map((commande) =>
        commande.id === commandeActiveId
          ? { ...commande, articles: transformeur(commande.articles) }
          : commande,
      ),
    );
  }

  function changerQuantiteArticle(id, delta) {
    modifierArticles((articles) =>
      articles.map((article) =>
        article.id === id
          ? {
              ...article,
              quantite: Math.max(1, article.quantite + delta),
            }
          : article,
      ),
    );
  }

  function supprimerArticle(id) {
    modifierArticles((articles) =>
      articles.filter((article) => article.id !== id),
    );
  }

  function basculerRemplacement(id) {
    modifierArticles((articles) =>
      articles.map((article) =>
        article.id === id
          ? {
              ...article,
              remplacement: article.remplacement
                ? null
                : 'Plantain vapeur (rupture Miondo)',
            }
          : article,
      ),
    );
  }

  function ajouterRemplacement() {
    afficherToast(
      'Catalogue des accompagnements et plats de remplacement à venir.',
    );
  }

  function validerAjustements() {
    if (!commandeService) return;

    if (commandeService.articles.length === 0) {
      afficherToast(
        'Ajoutez au moins un article avant de renvoyer la commande.',
      );
      return;
    }

    const suivante = prochaineCommandeAValider(commandeService.id);

    setCommandes((courant) =>
      courant.map((commande) =>
        commande.id === commandeService.id
          ? { ...commande, statut: 'ajustee' }
          : commande,
      ),
    );
    setPriorites((courant) =>
      courant.map((priorite) =>
        priorite.numero === commandeService.numero
          ? {
              ...priorite,
              statut: STATUTS_SERVICE.EN_CUISINE,
              badge: 'Ajustée',
              detail: 'Commande ajustée · renvoyée en cuisine',
              icone: 'sync_alt',
              action: null,
            }
          : priorite,
      ),
    );
    setSousEcranService(null);
    setOngletService('commandes');
    setModeAjustement('ajuster');
    afficherToast(
      `Commande ${commandeService.id} ajustée et renvoyée en cuisine.`,
    );

    if (suivante) {
      setCommandeActiveId(suivante.id);
      window.scrollTo({ top: 0 });
    }
  }

  function refuserCommande() {
    if (!commandeService) return;

    if (!motifRefus) {
      afficherToast('Choisissez un motif de refus.');
      return;
    }

    const motif = getMotifRefusById(motifRefus);
    const suivante = prochaineCommandeAValider(commandeService.id);

    setCommandes((courant) =>
      courant.map((commande) =>
        commande.id === commandeService.id
          ? {
              ...commande,
              statut: 'refusee',
              motifRefus: motif?.libelle ?? 'Motif non précisé',
              detailsRefus,
            }
          : commande,
      ),
    );
    setPriorites((courant) =>
      courant.filter(
        (priorite) => priorite.numero !== commandeService.numero,
      ),
    );
    setSousEcranService(null);
    setModeAjustement('ajuster');

    if (suivante) {
      setCommandeActiveId(suivante.id);
      setOngletService('commandes');
    } else {
      setOngletService('plan');
    }

    afficherToast(
      `Commande ${commandeService.id} refusée${
        motif ? ` — ${motif.libelle}` : ''
      }. Le client est notifié.`,
    );
  }

  function changerMoyenPaiement(id) {
    if (!MOYENS_PAIEMENT.some((moyen) => moyen.id === id)) return;
    setMoyenPaiement(id);
    if (id !== 'especes') setMontantRecu('');
  }

  function choisirMontantRecu(montant) {
    setMontantRecu(String(montant));
  }

  function changerMontantRecu(valeur) {
    setMontantRecu(String(valeur).replace(/[^\d]/g, ''));
  }

  function basculerDetailEncaissement() {
    setDetailEncaissement((courant) => !courant);
  }

  function confirmerEncaissement() {
    if (!encaissementService) return;

    const montant = Number(montantRecu) || 0;
    if (
      moyenPaiement === 'especes' &&
      montant > 0 &&
      montant < encaissementService.total
    ) {
      afficherToast('Le montant reçu est insuffisant.');
      return;
    }

    const restantes = tablesEncaissement.filter(
      (encaissement) => encaissement.id !== encaissementService.id,
    );
    const suivante = restantes[0] ?? null;

    setTablesEncaissement(restantes);
    setPriorites((courant) =>
      restantes.some(
        (encaissement) => encaissement.numero === encaissementService.numero,
      )
        ? courant
        : courant.filter(
            (priorite) => priorite.numero !== encaissementService.numero,
          ),
    );
    setSousEcranService(null);
    setOngletService('encaissements');
    setEncaissementActifId(suivante?.id ?? null);
    reinitialiserPaiement();
    afficherToast(
      `Table ${encaissementService.numero} — encaissement confirmé, table libérée.`,
    );
  }

  return {
    ongletService,
    ongletsService: ONGLETS_SERVICE,
    sousEcranService,
    prioritesService: priorites,
    syntheseService,
    appelService,
    appelsService: appels,
    citationService: CITATION_SERVICE,
    commandeService,
    commandesAValider,
    presenceConfirmee,
    modeAjustement,
    motifRefus,
    detailsRefus,
    motifsRefus: MOTIFS_REFUS,
    encaissementService,
    commandeEncaissement,
    tablesEncaissement,
    moyensPaiement: MOYENS_PAIEMENT,
    moyenPaiement,
    montantRecu,
    montantsRapides,
    detailEncaissement,
    changerOngletService,
    ouvrirAppels,
    fermerSousEcran,
    repondreAppel,
    selectionnerCommande,
    verifierTable,
    selectionnerTableEncaissement,
    encaisserTable,
    basculerPresence,
    envoyerEnCuisine,
    supprimerCommandeSansClient,
    ouvrirAjustement,
    changerModeAjustement,
    choisirMotifRefus,
    changerDetailsRefus,
    changerQuantiteArticle,
    supprimerArticle,
    basculerRemplacement,
    ajouterRemplacement,
    validerAjustements,
    refuserCommande,
    changerMoyenPaiement,
    choisirMontantRecu,
    changerMontantRecu,
    basculerDetailEncaissement,
    confirmerEncaissement,
  };
}
