import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  CITATION_SERVICE,
  MOTIFS_REFUS,
  MOYENS_PAIEMENT,
  ONGLETS_SERVICE,
  adapterAppelApi,
  adapterCommandeApi,
  changerStatutCommandeApi,
  commandeDepuisEncaissement,
  construireEncaissements,
  construirePriorites,
  getMontantsRapides,
  getMotifRefusById,
  getSyntheseService,
  listerAccompagnementsStaffApi,
  listerCommandesStaffApi,
  listerPlatsStaffApi,
  listerSessionsStaffApi,
  listerTablesPubliquesApi,
  modifierCommandeApi,
  validerPaiementSessionApi,
  verifierPresenceCommandeApi,
} from '../models/serviceModel';
import {
  acquitterAppelStaffApi,
  listerAppelsStaffApi,
} from '../models/appelModel';

/**
 * Contrôleur de l'espace service : onglet actif, appels, plan de salle,
 * commandes, ajustements et encaissements. Aucun rendu ici.
 *
 * Toutes les données viennent de l'API réelle : appels (`/api/staff/calls`),
 * sessions (`/api/staff/sessions`), commandes (`/api/staff/orders`), catalogue
 * (`/api/staff/menu/**`) et tables publiques (`/api/public/tables`). Le tout est
 * rafraîchi toutes les 5 s tant qu'un serveur est connecté ; aucune donnée de
 * service en dur ne subsiste.
 */
export function useServiceController({ afficherToast, sessionPersonnel }) {
  const [ongletService, setOngletService] = useState('plan');
  const [sousEcranService, setSousEcranService] = useState(null);
  const [appels, setAppels] = useState([]);
  const [commandes, setCommandes] = useState([]);
  const [sessionsActives, setSessionsActives] = useState([]);
  const [tablesParId, setTablesParId] = useState(() => new Map());
  const [commandeActiveId, setCommandeActiveId] = useState(null);
  const [presenceParCommande, setPresenceParCommande] = useState({});
  const [modeAjustement, setModeAjustement] = useState('ajuster');
  const [motifRefus, setMotifRefus] = useState('');
  const [detailsRefus, setDetailsRefus] = useState('');
  const [encaissementActifId, setEncaissementActifId] = useState(null);
  const [moyenPaiement, setMoyenPaiement] = useState('especes');
  const [montantRecu, setMontantRecu] = useState('');
  const [detailEncaissement, setDetailEncaissement] = useState(false);

  const tokenPersonnel = sessionPersonnel?.token ?? '';
  const estServeur = sessionPersonnel?.role === 'serveur';
  const chargementRef = useRef(false);
  const erreurSignaleeRef = useRef(false);

  /** Charge la salle entière (appels, sessions, commandes, catalogue, tables). */
  const chargerSalle = useCallback(
    async (signal) => {
      if (!estServeur || !tokenPersonnel || chargementRef.current) return;

      chargementRef.current = true;
      try {
        const [
          appelsApi,
          sessionsApi,
          commandesApi,
          platsApi,
          accompagnementsApi,
          tablesApi,
        ] = await Promise.all([
          listerAppelsStaffApi(tokenPersonnel, { signal }),
          listerSessionsStaffApi(tokenPersonnel, { signal }),
          listerCommandesStaffApi(tokenPersonnel, { signal }),
          listerPlatsStaffApi(tokenPersonnel, { signal }),
          listerAccompagnementsStaffApi(tokenPersonnel, { signal }),
          listerTablesPubliquesApi({ signal }),
        ]);

        const maintenant = Date.now();
        const platsParId = new Map(
          (platsApi ?? []).map((plat) => [String(plat.id), plat]),
        );
        const accompagnementsParId = new Map(
          (accompagnementsApi ?? []).map((item) => [String(item.id), item]),
        );

        setAppels(
          (appelsApi ?? []).map((appel) => adapterAppelApi(appel, maintenant)),
        );
        setTablesParId(
          new Map(
            (tablesApi ?? []).map((table) => [String(table.id), table.number]),
          ),
        );
        setSessionsActives(sessionsApi ?? []);
        setCommandes(
          (commandesApi ?? [])
            .map((commande) =>
              adapterCommandeApi(commande, {
                platsParId,
                accompagnementsParId,
                maintenant,
              }),
            )
            .filter(Boolean),
        );
        erreurSignaleeRef.current = false;
      } catch (erreur) {
        if (erreur?.name === 'AbortError') return;
        if (!erreurSignaleeRef.current) {
          erreurSignaleeRef.current = true;
          afficherToast(
            erreur?.message ?? "Impossible de charger l'espace service.",
          );
        }
      } finally {
        chargementRef.current = false;
      }
    },
    [afficherToast, estServeur, tokenPersonnel],
  );

  useEffect(() => {
    if (!estServeur || !tokenPersonnel) {
      setAppels([]);
      setCommandes([]);
      setSessionsActives([]);
      setTablesParId(new Map());
      return undefined;
    }

    const controleur = new AbortController();
    chargerSalle(controleur.signal);
    const minuterie = window.setInterval(
      () => chargerSalle(controleur.signal),
      5000,
    );

    return () => {
      window.clearInterval(minuterie);
      controleur.abort();
    };
  }, [chargerSalle, estServeur, tokenPersonnel]);

  const priorites = useMemo(() => construirePriorites(commandes), [commandes]);
  const tablesEncaissement = useMemo(
    () =>
      construireEncaissements({
        sessions: sessionsActives,
        commandes,
        tablesParId,
      }),
    [commandes, sessionsActives, tablesParId],
  );

  // La commande ouverte reste celle de l'utilisateur ; à défaut, la première à valider.
  useEffect(() => {
    if (commandeActiveId && commandes.some((c) => c.id === commandeActiveId)) {
      return;
    }
    setCommandeActiveId(
      commandes.find((commande) => commande.statut === 'a_valider')?.id ?? null,
    );
  }, [commandeActiveId, commandes]);

  // Même logique pour l'addition affichée à l'onglet Encaissements.
  useEffect(() => {
    if (tablesEncaissement.some((e) => e.id === encaissementActifId)) return;
    setEncaissementActifId(tablesEncaissement[0]?.id ?? null);
  }, [tablesEncaissement, encaissementActifId]);

  const syntheseService = getSyntheseService(
    appels,
    priorites,
    tablesEncaissement,
  );
  const appelService = appels[0] ?? null;
  const commandesAValider = commandes.filter(
    (commande) => commande.statut === 'a_valider',
  );
  const commandeService =
    commandes.find((commande) => commande.id === commandeActiveId) ?? null;
  const presenceConfirmee = commandeActiveId
    ? (presenceParCommande[commandeActiveId] ?? true)
    : true;
  const encaissementService =
    tablesEncaissement.find((e) => e.id === encaissementActifId) ?? null;
  const commandeEncaissement = commandeDepuisEncaissement(
    encaissementService,
    commandes,
  );
  const montantsRapides = encaissementService
    ? getMontantsRapides(encaissementService.total)
    : [];

  function reinitialiserPaiement() {
    setMoyenPaiement('especes');
    setMontantRecu('');
    setDetailEncaissement(false);
  }

  function changerOngletService(id) {
    if (!ONGLETS_SERVICE.some((onglet) => onglet.id === id)) return;

    setOngletService(id);
    setSousEcranService(null);

    if (id === 'encaissements') reinitialiserPaiement();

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

      afficherToast(erreur?.message ?? "L'appel n'a pas pu être acquitté.");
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

  /**
   * Confirme la présence des convives. La présence réelle est vérifiée côté
   * serveur (`GET /api/staff/orders/{id}/presence`) : au moins une session doit
   * être active sur la table.
   */
  async function basculerPresence() {
    if (!commandeActiveId) return;
    const id = commandeActiveId;

    if (!estServeur || !tokenPersonnel) {
      setPresenceParCommande((courant) => ({
        ...courant,
        [id]: !(courant[id] ?? true),
      }));
      return;
    }

    try {
      const presente = await verifierPresenceCommandeApi(id, tokenPersonnel);
      setPresenceParCommande((courant) => ({ ...courant, [id]: Boolean(presente) }));
      afficherToast(
        presente
          ? 'Présence des convives confirmée.'
          : 'Aucune session active sur cette table.',
      );
    } catch (erreur) {
      afficherToast(
        erreur?.message ?? 'Impossible de vérifier la présence des convives.',
      );
    }
  }

  /** Transmet la commande ouverte à la cuisine (SERVER → SENT_TO_KITCHEN). */
  async function envoyerEnCuisine() {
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

    if (!estServeur || !tokenPersonnel) {
      afficherToast('Connectez-vous en serveur pour transmettre une commande.');
      return;
    }

    try {
      await changerStatutCommandeApi(
        commandeService.id,
        { statut: 'SENT_TO_KITCHEN' },
        tokenPersonnel,
      );
      afficherToast(
        `Commande ${commandeService.id} — Table ${commandeService.numero} transmise au Chef.`,
      );
      await chargerSalle();
    } catch (erreur) {
      afficherToast(
        erreur?.message ?? "La commande n'a pas pu être transmise au Chef.",
      );
    }
  }

  /**
   * Cas « aucun convive » : le serveur constate la table vide et refuse la
   * commande (SERVER → REJECTED), puis revient au plan de salle.
   */
  async function supprimerCommandeSansClient() {
    if (!commandeService) return;

    if (presenceConfirmee) {
      afficherToast(
        "Confirmez d'abord l'absence de convives pour supprimer la commande.",
      );
      return;
    }

    if (!estServeur || !tokenPersonnel) {
      afficherToast('Connectez-vous en serveur pour gérer les commandes.');
      return;
    }

    try {
      await changerStatutCommandeApi(
        commandeService.id,
        { statut: 'REJECTED', motif: 'Convives absents' },
        tokenPersonnel,
      );
      afficherToast(
        `Commande ${commandeService.id} supprimée — Table ${commandeService.numero} sans convives, table libérée.`,
      );
      setSousEcranService(null);
      setOngletService('plan');
      await chargerSalle();
    } catch (erreur) {
      afficherToast(
        erreur?.message ?? "La commande n'a pas pu être supprimée.",
      );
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

  /** Enregistre les lignes ajustées (PUT) puis transmet la commande à la cuisine. */
  async function validerAjustements() {
    if (!commandeService) return;

    if (commandeService.articles.length === 0) {
      afficherToast(
        'Ajoutez au moins un article avant de renvoyer la commande.',
      );
      return;
    }

    if (!estServeur || !tokenPersonnel) {
      afficherToast('Connectez-vous en serveur pour ajuster une commande.');
      return;
    }

    try {
      const items = commandeService.articles.map((article) => ({
        dishId: article.platId,
        optionIds: article.optionIds ?? [],
        accompanimentIds: article.accompanimentIds ?? [],
        quantity: article.quantite,
        notes: article.notes ?? '',
      }));

      await modifierCommandeApi(
        commandeService.id,
        { notes: commandeService.note ?? '', items },
        tokenPersonnel,
      );
      await changerStatutCommandeApi(
        commandeService.id,
        { statut: 'SENT_TO_KITCHEN' },
        tokenPersonnel,
      );

      setSousEcranService(null);
      setOngletService('commandes');
      setModeAjustement('ajuster');
      afficherToast(
        `Commande ${commandeService.id} ajustée et renvoyée en cuisine.`,
      );
      await chargerSalle();
    } catch (erreur) {
      afficherToast(
        erreur?.message ?? "Les ajustements n'ont pas pu être enregistrés.",
      );
    }
  }

  /** Refuse la commande ouverte (SERVER → REJECTED, motif obligatoire). */
  async function refuserCommande() {
    if (!commandeService) return;

    if (!motifRefus) {
      afficherToast('Choisissez un motif de refus.');
      return;
    }

    if (!estServeur || !tokenPersonnel) {
      afficherToast('Connectez-vous en serveur pour refuser une commande.');
      return;
    }

    const motif = getMotifRefusById(motifRefus);
    const raison = detailsRefus.trim() || motif?.libelle || 'Motif non précisé';

    try {
      await changerStatutCommandeApi(
        commandeService.id,
        { statut: 'REJECTED', motif: raison },
        tokenPersonnel,
      );
      setSousEcranService(null);
      setOngletService('commandes');
      setModeAjustement('ajuster');
      afficherToast(
        `Commande ${commandeService.id} refusée${
          motif ? ` — ${motif.libelle}` : ''
        }. Le client est notifié.`,
      );
      await chargerSalle();
    } catch (erreur) {
      afficherToast(
        erreur?.message ?? "Le refus n'a pas pu être enregistré.",
      );
    }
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

  /**
   * Encaisse la table ouverte : le paiement est enregistré côté serveur
   * (`POST /api/staff/sessions/{id}/payment`) et la session passe en CLOSED,
   * ce qui libère la table. Le rendu de monnaie reste calculé à l'écran.
   */
  async function confirmerEncaissement() {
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

    if (!estServeur || !tokenPersonnel) {
      afficherToast('Connectez-vous en serveur pour encaisser une table.');
      return;
    }

    try {
      await validerPaiementSessionApi(encaissementService.id, tokenPersonnel);
      afficherToast(
        `Table ${encaissementService.numero} encaissée — table libérée.`,
      );
      reinitialiserPaiement();
      await chargerSalle();
    } catch (erreur) {
      if (erreur?.statut === 409) {
        afficherToast(
          `Table ${encaissementService.numero} — addition déjà encaissée.`,
        );
        reinitialiserPaiement();
        await chargerSalle();
        return;
      }

      afficherToast(
        erreur?.message ?? "L'encaissement n'a pas pu être enregistré.",
      );
    }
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
