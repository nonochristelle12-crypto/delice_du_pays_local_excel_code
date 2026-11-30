import { useCallback, useEffect, useRef, useState } from 'react';
import {
  ACCOMPAGNEMENTS,
  NIVEAUX_PIMENT,
  getGroupesMenu,
  getPlatsSignature,
} from '../models/platModel';
import { chargerMenu } from '../models/menuModel';
import {
  TABLES,
  TABLE_PAR_DEFAUT,
  chargerTable,
  getTableByNumero,
  normaliserNumeroTable,
  sauvegarderTable,
} from '../models/tableModel';
import {
  authentifierSessionClient,
  chargerSessionClient,
  effacerSessionClient,
  ouvrirSessionClient,
  sauvegarderSessionClient,
} from '../models/sessionClientModel';
import {
  lireNumeroTableDepuisUrl,
  mettreAJourUrlTable,
  revenirUrlAccueil,
} from '../models/routeModel';
import { appelerServeurApi } from '../models/appelModel';
import { compterMembresParRole } from '../models/personnelModel';
import { afficherNotification } from '../models/notificationModel';
import { ECRANS } from './ecrans';
import { useAccompagnementsController } from './accompagnementsController';
import { useCommandeController } from './commandeController';
import { useCreationPlatController } from './creationPlatController';
import { useGestionMenuController } from './gestionMenuController';
import { useHistoriqueController } from './historiqueController';
import { useInstallationController } from './installationController';
import { useKdsController } from './kdsController';
import { useMenuController } from './menuController';
import { useNotificationsController } from './notificationsController';
import { usePanierController } from './panierController';
import { usePersonnelController } from './personnelController';
import { useServiceController } from './serviceController';

export { ECRANS };

const DUREE_TOAST = 3200;

/** Écrans atteignables depuis la barre d'onglets de l'espace Direction. */
const ONGLETS_DIRECTION = ['menu', 'creation', 'accompagnements', 'historique'];

/**
 * Contrôleur applicatif : façade qui compose les contrôleurs spécialisés
 * (installation, personnel, panier, menu, commande) et conserve la
 * navigation, la table et les notifications. L'API exposée aux vues reste
 * identique.
 */
export function useAppController() {
  const [ecran, setEcran] = useState(ECRANS.TABLE);
  // La session n'est publiée qu'après validation : aucun appel API client
  // (commandes, appels serveur) ne part avec un jeton potentiellement périmé.
  const [sessionClient, setSessionClient] = useState(null);
  const [sessionEtat, setSessionEtat] = useState(() => ({
    chargement:
      Boolean(chargerSessionClient()) ||
      Boolean(normaliserNumeroTable(lireNumeroTableDepuisUrl())),
    erreur: '',
  }));
  const [table, setTable] = useState(() => {
    const session = chargerSessionClient();
    if (session) {
      return getTableByNumero(session.tableNumber) ?? TABLE_PAR_DEFAUT;
    }
    return chargerTable() ?? TABLE_PAR_DEFAUT;
  });
  const [tableConfirmee, setTableConfirmee] = useState(false);
  const [tableSelectionnee, setTableSelectionnee] = useState(
    () =>
      normaliserNumeroTable(lireNumeroTableDepuisUrl()) ?? table.numero,
  );
  const [confirmationChangement, setConfirmationChangement] = useState(null);
  const [toast, setToast] = useState(null);
  const [ecranDirection, setEcranDirection] = useState('menu');
  const [vueCuisine, setVueCuisine] = useState(false);

  const afficherToast = useCallback((message) => {
    setToast({ id: Date.now(), message });
  }, []);

  useEffect(() => {
    if (!toast) return undefined;
    const minuteur = window.setTimeout(() => setToast(null), DUREE_TOAST);
    return () => window.clearTimeout(minuteur);
  }, [toast]);

  /** Installe une session validée et reflète la table dans l'URL. */
  const appliquerSession = useCallback((session) => {
    const tableSession =
      getTableByNumero(session.tableNumber) ?? TABLE_PAR_DEFAUT;

    setSessionClient(session);
    setTable(tableSession);
    setTableConfirmee(true);
    setTableSelectionnee(session.tableNumber);
    sauvegarderTable(tableSession);
    sauvegarderSessionClient(session);
    mettreAJourUrlTable(session.tableNumber);
  }, []);

  /** Session expirée ou fermée : retour au choix de table, panier conservé. */
  const expirerSession = useCallback(
    (
      message = 'Votre session a expiré. Choisissez à nouveau votre table.',
    ) => {
      effacerSessionClient();
      setSessionClient(null);
      setTableConfirmee(false);
      setConfirmationChangement(null);
      setSessionEtat({ chargement: false, erreur: '' });
      setEcran(ECRANS.TABLE);
      revenirUrlAccueil();
      afficherToast(message);
    },
    [afficherToast],
  );

  /** Ouvre une nouvelle session client pour la table demandée. */
  const ouvrirSessionPourTable = useCallback(
    async (numero) => {
      setSessionEtat({ chargement: true, erreur: '' });

      try {
        const session = await ouvrirSessionClient(numero);
        appliquerSession(session);
        setSessionEtat({ chargement: false, erreur: '' });
        setEcran(ECRANS.ACCUEIL);
        return session;
      } catch (erreur) {
        const message =
          erreur?.message ?? "La table n'a pas pu être ouverte.";
        setSessionEtat({ chargement: false, erreur: message });
        afficherToast(message);
        setEcran(ECRANS.TABLE);
        return null;
      }
    },
    [appliquerSession, afficherToast],
  );

  // Au démarrage : QR `/t/{numéro}` puis reprise de la session existante.
  // Une session valide n'est jamais rouverte (`open`) : on l'authentifie.
  const initialisationLancee = useRef(false);

  useEffect(() => {
    if (initialisationLancee.current) return;
    initialisationLancee.current = true;

    const numeroRoute = normaliserNumeroTable(lireNumeroTableDepuisUrl());
    const sessionStockee = chargerSessionClient();

    async function demarrer() {
      if (sessionStockee) {
        // Un QR scanné pour une autre table remplace la session locale.
        if (numeroRoute && sessionStockee.tableNumber !== numeroRoute) {
          await ouvrirSessionPourTable(numeroRoute);
          return;
        }

        try {
          await authentifierSessionClient(sessionStockee.token);
          appliquerSession(sessionStockee);
          setSessionEtat({ chargement: false, erreur: '' });
          setEcran(ECRANS.ACCUEIL);
        } catch (erreur) {
          effacerSessionClient();
          setSessionClient(null);
          setTableConfirmee(false);
          setSessionEtat({ chargement: false, erreur: '' });

          if (numeroRoute) {
            await ouvrirSessionPourTable(numeroRoute);
          } else {
            setEcran(ECRANS.TABLE);
            if (erreur?.statut !== 401) {
              afficherToast(
                "La session précédente n'a pas pu être reprise.",
              );
            }
          }
        }
        return;
      }

      if (numeroRoute) {
        await ouvrirSessionPourTable(numeroRoute);
        return;
      }

      setSessionEtat({ chargement: false, erreur: '' });
    }

    demarrer();
  }, [appliquerSession, ouvrirSessionPourTable, afficherToast]);

  function naviguer(cible) {
    if (cible === ECRANS.PANIER && !tableConfirmee) {
      afficherToast("Choisissez d'abord votre table pour commander.");
      setEcran(ECRANS.TABLE);
      return;
    }

    if (cible === ECRANS.TABLE) {
      setTableSelectionnee(table.numero);
      setEcran(ECRANS.TABLE);
      return;
    }
    setEcran(cible);
  }

  const installationCtrl = useInstallationController({ afficherToast });
  const notificationsCtrl = useNotificationsController({ afficherToast });
  const panierCtrl = usePanierController({ afficherToast });
  const personnelCtrl = usePersonnelController({
    masquerInviteInstallation: installationCtrl.masquerInviteInstallation,
  });
  const serviceCtrl = useServiceController({
    afficherToast,
    sessionPersonnel: personnelCtrl.sessionPersonnel,
  });
  const kdsCtrl = useKdsController({ afficherToast });
  const gestionMenuCtrl = useGestionMenuController({ afficherToast });
  const creationPlatCtrl = useCreationPlatController({ afficherToast });
  const accompagnementsCtrl = useAccompagnementsController({ afficherToast });
  const historiqueCtrl = useHistoriqueController({ afficherToast });
  const menuCtrl = useMenuController({
    ecran,
    naviguer,
    optionsPlat: panierCtrl.optionsPlat,
    enregistrerOptions: panierCtrl.enregistrerOptions,
    ajouterAuPanier: panierCtrl.ajouterAuPanier,
    afficherToast,
  });
  const commandeCtrl = useCommandeController({
    table,
    sessionClient,
    articlesCommande: panierCtrl.articlesCommande,
    viderPanier: panierCtrl.viderPanier,
    naviguer,
    afficherToast,
    onSessionExpiree: expirerSession,
  });

  const [menuEtat, setMenuEtat] = useState({
    chargement: true,
    source: 'demo',
    erreur: '',
  });
  const erreurMenuSignalee = useRef(false);
  const purgerPanierRef = useRef(panierCtrl.purgerLignesInvalides);
  purgerPanierRef.current = panierCtrl.purgerLignesInvalides;

  // Charge la carte réelle au démarrage ; en cas d'échec, la carte de
  // démonstration reste affichée pour ne jamais bloquer le service.
  useEffect(() => {
    const controleur = new AbortController();

    chargerMenu({ signal: controleur.signal })
      .then(() => {
        if (controleur.signal.aborted) return;
        purgerPanierRef.current();
        setMenuEtat({ chargement: false, source: 'api', erreur: '' });
      })
      .catch((erreur) => {
        if (erreur?.name === 'AbortError' || controleur.signal.aborted) return;

        setMenuEtat({
          chargement: false,
          source: 'demo',
          erreur: erreur?.message ?? 'API du menu indisponible',
        });

        if (!erreurMenuSignalee.current) {
          erreurMenuSignalee.current = true;
          afficherToast(
            "Carte de démonstration : l'API du menu est indisponible.",
          );
        }
      });

    return () => controleur.abort();
  }, [afficherToast]);

  const { tickets, nbCommandes, nbArticlesCommande } = commandeCtrl;
  const { nbArticles, totalPanier } = panierCtrl;
  const nbAppelsService = serviceCtrl.syntheseService.appels;

  let resumePersonnel = null;
  if (personnelCtrl.sessionPersonnel) {
    const { sessionPersonnel } = personnelCtrl;

    if (sessionPersonnel.role === 'serveur') {
      resumePersonnel = {
        stats: [
          { valeur: serviceCtrl.syntheseService.actives, libelle: 'Actives' },
          {
            valeur: serviceCtrl.syntheseService.enCuisine,
            libelle: 'En cuisine',
          },
          {
            valeur: serviceCtrl.syntheseService.aEncaisser,
            libelle: 'À encaisser',
          },
        ],
        message:
          nbAppelsService > 0
            ? `Plan de salle · ${nbAppelsService} appel${nbAppelsService > 1 ? 's' : ''} en attente.`
            : 'Plan de salle · Aucun appel en attente.',
      };
    } else if (sessionPersonnel.role === 'cuisinier') {
      const premierTicket = tickets[0] ?? null;

      resumePersonnel = {
        stats: [
          { valeur: nbCommandes, libelle: 'En cuisine' },
          { valeur: nbArticlesCommande, libelle: 'Articles' },
          {
            valeur: premierTicket
              ? `${premierTicket.suivi.etapeCourante}/3`
              : '—',
            libelle: 'Étape',
          },
        ],
        message: premierTicket
          ? `${premierTicket.commande.numero} · Table ${premierTicket.commande.table.numero} · ${premierTicket.nbArticles} article${premierTicket.nbArticles > 1 ? 's' : ''} à préparer.`
          : 'Aucune commande en préparation pour le moment.',
      };
    } else {
      resumePersonnel = {
        stats: [
          { valeur: gestionMenuCtrl.metriques.total, libelle: 'Plats' },
          { valeur: gestionMenuCtrl.metriques.actifs, libelle: 'Actifs' },
          { valeur: gestionMenuCtrl.metriques.enAttente, libelle: 'À valider' },
        ],
        message: `${compterMembresParRole('serveur')} serveurs · ${compterMembresParRole('cuisinier')} en cuisine · Gestion du menu & disponibilités.`,
      };
    }
  }

  function fermerToast() {
    setToast(null);
  }

  function selectionnerTable(numero) {
    if (getTableByNumero(numero)) {
      setTableSelectionnee(numero);
    }
  }

  async function confirmerTable() {
    const tableChoisie = getTableByNumero(tableSelectionnee);
    if (!tableChoisie) return;

    if (sessionClient && tableChoisie.numero !== table.numero) {
      setConfirmationChangement(tableChoisie);
      return;
    }

    await appliquerTable(tableChoisie);
  }

  async function appliquerTable(tableChoisie) {
    setConfirmationChangement(null);

    // Même table et session encore valide : aucune nouvelle session à ouvrir.
    if (
      sessionClient &&
      sessionClient.tableNumber === tableChoisie.numero
    ) {
      setTable(tableChoisie);
      setTableConfirmee(true);
      setTableSelectionnee(tableChoisie.numero);
      sauvegarderTable(tableChoisie);
      mettreAJourUrlTable(tableChoisie.numero);
      afficherToast(`Emplacement confirmé : Table ${tableChoisie.numero}`);
      setEcran(ECRANS.ACCUEIL);
      return;
    }

    const session = await ouvrirSessionPourTable(tableChoisie.numero);
    if (session) {
      afficherToast(`Emplacement confirmé : Table ${tableChoisie.numero}`);
    }
  }

  async function confirmerChangementTable() {
    if (!confirmationChangement) return;

    const tableChoisie = confirmationChangement;
    await appliquerTable(tableChoisie);
  }

  function annulerChangementTable() {
    setConfirmationChangement(null);
    setTableSelectionnee(table.numero);
  }

  async function appelerServeur() {
    if (!sessionClient?.token) {
      afficherToast(
        sessionEtat.chargement
          ? 'Connexion à votre table en cours… réessayez dans un instant.'
          : 'Choisissez votre table pour appeler un serveur.',
      );
      return;
    }

    try {
      await appelerServeurApi(sessionClient.token);
      afficherToast(
        `${table.serveur} a été alerté pour la Table ${table.numero}. Il arrive d'ici 1 minute.`,
      );
      afficherNotification({
        titre: `Table ${table.numero} — appel serveur`,
        corps: `${table.serveur} est demandé à la table ${table.numero}.`,
        tag: `appel-table-${table.numero}`,
      });
    } catch (erreur) {
      if (erreur?.statut === 401) {
        expirerSession();
        return;
      }

      afficherToast(
        erreur?.message ?? "L'appel du serveur n'a pas pu être envoyé.",
      );
    }
  }

  function ouvrirMenu() {
    naviguer(ECRANS.MENU);
  }

  function retourSelectionTable() {
    naviguer(ECRANS.TABLE);
  }

  function ouvrirCreationPlat() {
    changerOngletDirection('creation');
  }

  function retourGestionMenu() {
    changerOngletDirection('menu');
  }

  /**
   * Navigation par onglets dans les espaces Direction / Cuisine.
   * L'onglet « kds » bascule l'affichage vers l'écran Cuisine ; les autres
   * reviennent dans l'espace Direction sur l'écran demandé.
   */
  function changerOngletDirection(id) {
    if (id === 'kds') {
      setVueCuisine(true);
      return;
    }

    if (!ONGLETS_DIRECTION.includes(id)) return;
    setVueCuisine(false);
    setEcranDirection(id);
  }

  function connecterPersonnel() {
    setEcranDirection('menu');
    setVueCuisine(false);
    personnelCtrl.connecterPersonnel();
  }

  function deconnecterPersonnel() {
    setEcranDirection('menu');
    setVueCuisine(false);
    personnelCtrl.deconnecterPersonnel();
  }

  return {
    ecran,
    table,
    tableConfirmee,
    tables: TABLES,
    tableSelectionnee,
    confirmationChangement,
    sessionClient,
    sessionEtat,
    panier: panierCtrl.panier,
    platsSignature: getPlatsSignature(),
    groupesMenu: getGroupesMenu(),
    menuEtat,
    groupeMenu: menuCtrl.groupeMenu,
    categorieMenu: menuCtrl.categorieMenu,
    affichageMenu: menuCtrl.affichageMenu,
    platsMenu: menuCtrl.platsMenu,
    platOuvert: menuCtrl.platOuvert,
    platFavori: menuCtrl.platFavori,
    platComplement: panierCtrl.platComplement,
    ecranRetourPlat: menuCtrl.ecranRetourPlat,
    quantiteComplement: panierCtrl.quantiteComplement,
    accompagnementComplement: panierCtrl.accompagnementComplement,
    pimentComplement: panierCtrl.pimentComplement,
    optionsComplement: panierCtrl.optionsComplement,
    noteComplement: panierCtrl.noteComplement,
    quantiteDetail: menuCtrl.quantiteDetail,
    accompagnement: menuCtrl.accompagnement,
    piment: menuCtrl.piment,
    optionsDetail: menuCtrl.optionsDetail,
    noteChef: menuCtrl.noteChef,
    accompagnements: ACCOMPAGNEMENTS,
    niveauxPiment: NIVEAUX_PIMENT,
    articlesCommande: panierCtrl.articlesCommande,
    noteCommande: commandeCtrl.noteCommande,
    envoiEnCours: commandeCtrl.envoiEnCours,
    erreurEnvoi: commandeCtrl.erreurEnvoi,
    annulationEnCours: commandeCtrl.annulationEnCours,
    erreurCommande: commandeCtrl.erreurCommande,
    tickets,
    quantitesPanier: panierCtrl.quantitesPanier,
    totalPanier,
    toast,
    nbArticles,
    installation: installationCtrl.installation,
    inviteInstallation: installationCtrl.inviteInstallation,
    etapesInstallation: installationCtrl.etapesInstallation,
    notificationsSupportees: notificationsCtrl.notificationsSupportees,
    notificationsActives: notificationsCtrl.notificationsActives,
    permissionNotifications: notificationsCtrl.permissionNotifications,
    basculerNotifications: notificationsCtrl.basculerNotifications,
    personnelOuvert: personnelCtrl.personnelOuvert,
    sessionPersonnel: personnelCtrl.sessionPersonnel,
    roleSessionPersonnel: personnelCtrl.roleSessionPersonnel,
    rolesPersonnel: personnelCtrl.rolesPersonnel,
    rolePersonnel: personnelCtrl.rolePersonnel,
    membresPersonnel: personnelCtrl.membresPersonnel,
    membrePersonnel: personnelCtrl.membrePersonnel,
    membrePersonnelId: personnelCtrl.membrePersonnelId,
    emailPersonnel: personnelCtrl.emailPersonnel,
    motDePassePersonnel: personnelCtrl.motDePassePersonnel,
    connexionEnCours: personnelCtrl.connexionEnCours,
    erreurPersonnel: personnelCtrl.erreurPersonnel,
    resumePersonnel,
    service: serviceCtrl,
    kds: kdsCtrl,
    menuGestion: gestionMenuCtrl,
    creationPlat: creationPlatCtrl,
    accompagnementsGestion: accompagnementsCtrl,
    historique: historiqueCtrl,
    ecranDirection,
    vueCuisine,
    selectionnerTable,
    confirmerTable,
    confirmerChangementTable,
    annulerChangementTable,
    appelerServeur,
    ouvrirPersonnel: personnelCtrl.ouvrirPersonnel,
    fermerPersonnel: personnelCtrl.fermerPersonnel,
    changerRolePersonnel: personnelCtrl.changerRolePersonnel,
    changerMembrePersonnel: personnelCtrl.changerMembrePersonnel,
    changerEmailPersonnel: personnelCtrl.changerEmailPersonnel,
    changerMotDePassePersonnel: personnelCtrl.changerMotDePassePersonnel,
    connecterPersonnel,
    deconnecterPersonnel,
    ouvrirCreationPlat,
    retourGestionMenu,
    changerOngletDirection,
    ouvrirComplements: panierCtrl.ouvrirComplements,
    fermerComplements: panierCtrl.fermerComplements,
    changerAccompagnementComplement: panierCtrl.changerAccompagnementComplement,
    changerPimentComplement: panierCtrl.changerPimentComplement,
    basculerOptionComplement: panierCtrl.basculerOptionComplement,
    changerNoteComplement: panierCtrl.changerNoteComplement,
    incrementerQuantiteComplement: panierCtrl.incrementerQuantiteComplement,
    decrementerQuantiteComplement: panierCtrl.decrementerQuantiteComplement,
    ajouterPlatComplement: panierCtrl.ajouterPlatComplement,
    retirerPlat: panierCtrl.retirerPlat,
    incrementerPlatCommande: panierCtrl.incrementerPlatCommande,
    retirerPlatCommande: panierCtrl.retirerPlatCommande,
    supprimerPlatCommande: panierCtrl.supprimerPlatCommande,
    changerNoteCommande: commandeCtrl.changerNoteCommande,
    envoyerCommande: commandeCtrl.envoyerCommande,
    annulerCommande: commandeCtrl.annulerCommande,
    changerGroupeMenu: menuCtrl.changerGroupeMenu,
    changerCategorieMenu: menuCtrl.changerCategorieMenu,
    changerAffichageMenu: menuCtrl.changerAffichageMenu,
    ouvrirPlat: menuCtrl.ouvrirPlat,
    fermerPlat: menuCtrl.fermerPlat,
    changerAccompagnement: menuCtrl.changerAccompagnement,
    changerPiment: menuCtrl.changerPiment,
    basculerOptionDetail: menuCtrl.basculerOptionDetail,
    changerNote: menuCtrl.changerNote,
    incrementerQuantiteDetail: menuCtrl.incrementerQuantiteDetail,
    decrementerQuantiteDetail: menuCtrl.decrementerQuantiteDetail,
    ajouterPlatDetail: menuCtrl.ajouterPlatDetail,
    partagerPlat: menuCtrl.partagerPlat,
    basculerFavori: menuCtrl.basculerFavori,
    ouvrirMenu,
    naviguer,
    retourSelectionTable,
    fermerToast,
    ouvrirInviteInstallation: installationCtrl.ouvrirInviteInstallation,
    fermerInviteInstallation: installationCtrl.fermerInviteInstallation,
    installerApplication: installationCtrl.installerApplication,
  };
}
