import { useEffect, useRef, useState } from 'react';
import {
  ETAPES_SUIVI,
  adapterCommande,
  annulerCommandeApi,
  chargerAnnulationsRefusees,
  chargerCommandes,
  chargerCommandesApi,
  envoyerCommandeApi,
  estCommandeActive,
  genererIdRequete,
  getSuiviCommande,
  sauvegarderAnnulationsRefusees,
  sauvegarderCommandes,
} from '../models/commandeModel';
import { afficherNotification } from '../models/notificationModel';
import { ECRANS } from './ecrans';

const INTERVALLE_RAFRAICHISSEMENT = 5000;

function libelleEtape(etape) {
  return ETAPES_SUIVI.find((element) => element.numero === etape)?.titre ?? '';
}

function signatureEnvoi(articles, note) {
  const lignes = articles.map((article) =>
    [
      article.id,
      article.quantite,
      [...(article.optionIds ?? [])].sort().join(','),
      article.accompagnement ?? '',
      article.piment ?? '',
      article.note ?? '',
    ].join(':'),
  );

  return `${note}|${lignes.join('|')}`;
}

function trierCommandes(liste) {
  return [...liste].sort(
    (a, b) => new Date(b.createdAt ?? 0) - new Date(a.createdAt ?? 0),
  );
}

/**
 * Contrôleur des commandes : envoi à l'API, suivi par polling et annulation.
 *
 * Le panier reste local ; seules les commandes validées sont stockées côté
 * serveur. Les réponses brutes sont mises en cache pour un affichage immédiat
 * au rechargement, puis rafraîchies tant qu'une commande est active.
 */
export function useCommandeController({
  table,
  sessionClient,
  articlesCommande,
  viderPanier,
  naviguer,
  afficherToast,
  onSessionExpiree,
}) {
  const [commandesBrutes, setCommandesBrutes] = useState(() =>
    chargerCommandes(),
  );
  const [noteCommande, setNoteCommande] = useState('');
  const [envoiEnCours, setEnvoiEnCours] = useState(false);
  const [erreurEnvoi, setErreurEnvoi] = useState('');
  const [annulationEnCours, setAnnulationEnCours] = useState(null);
  const [erreurCommande, setErreurCommande] = useState('');
  // Le backend masque SENT_TO_KITCHEN en PENDING côté client : une annulation
  // refusée (409) est le seul signal fiable. On mémorise l'identifiant pour ne
  // plus proposer le bouton sur cette commande.
  const [annulationsRefusees, setAnnulationsRefusees] = useState(
    () => chargerAnnulationsRefusees(),
  );

  const etapesPrecedentes = useRef(null);
  const requeteEnCours = useRef({ signature: '', id: '' });
  const rafraichissementEnCours = useRef(false);
  const expirationSignalee = useRef(false);
  const rafraichirRef = useRef(null);
  const sessionRef = useRef(sessionClient);
  const expirationRef = useRef(onSessionExpiree);

  useEffect(() => {
    sessionRef.current = sessionClient;
    expirationRef.current = onSessionExpiree;
  }, [sessionClient, onSessionExpiree]);

  const sessionId = sessionClient?.id;
  const sessionToken = sessionClient?.token;

  // Ne jamais afficher les commandes d'une session précédente (autre table).
  const commandes = (sessionId
    ? commandesBrutes.filter((commande) => commande.sessionId === sessionId)
    : []
  )
    .map(adapterCommande)
    .filter(Boolean)
    .sort(
      (a, b) => new Date(b.creeeLe ?? 0) - new Date(a.creeeLe ?? 0),
    );

  // File enrichie pour l'affichage : la plus récente en tête.
  const tickets = commandes.map((commande) => {
    const suivi = getSuiviCommande(commande);

    return {
      commande,
      suivi: annulationsRefusees.has(commande.id)
        ? { ...suivi, annulable: false }
        : suivi,
      nbArticles: commande.articles.reduce(
        (total, article) => total + article.quantite,
        0,
      ),
    };
  });
  const nbCommandes = commandes.length;
  const nbArticlesCommande = tickets.reduce(
    (total, ticket) => total + ticket.nbArticles,
    0,
  );
  const aDesCommandesActives = commandes.some(estCommandeActive);

  // Cache local des réponses brutes (affichage immédiat au rechargement).
  useEffect(() => {
    sauvegarderCommandes(commandesBrutes);
  }, [commandesBrutes]);

  // Le message d'erreur d'annulation ne doit pas rester indéfiniment affiché.
  useEffect(() => {
    if (!erreurCommande) return undefined;

    const minuteur = window.setTimeout(() => setErreurCommande(''), 8000);
    return () => window.clearTimeout(minuteur);
  }, [erreurCommande]);

  // Les refus d'annulation survivent à un rechargement de l'onglet.
  useEffect(() => {
    sauvegarderAnnulationsRefusees(annulationsRefusees);
  }, [annulationsRefusees]);

  /**
   * Recharge la liste depuis l'API. En cas de 401 (session expirée), le
   * contrôleur applicatif reprend la main : retour au choix de table sans
   * perdre le panier.
   */
  async function rafraichirCommandes({ silencieux = true } = {}) {
    const session = sessionRef.current;
    if (!session?.token || rafraichissementEnCours.current) return;

    rafraichissementEnCours.current = true;

    try {
      const liste = await chargerCommandesApi(session.token);
      setCommandesBrutes(trierCommandes(liste));
      expirationSignalee.current = false;
    } catch (erreur) {
      if (erreur?.statut === 401) {
        if (!expirationSignalee.current) {
          expirationSignalee.current = true;
          expirationRef.current?.();
        }
        return;
      }

      if (!silencieux) {
        afficherToast(
          erreur?.message ?? 'Le suivi des commandes est momentanément indisponible.',
        );
      }
    } finally {
      rafraichissementEnCours.current = false;
    }
  }

  useEffect(() => {
    rafraichirRef.current = rafraichirCommandes;
  });

  // Chargement initial (ou changement de session).
  useEffect(() => {
    if (!sessionToken) return undefined;

    let annule = false;
    expirationSignalee.current = false;

    chargerCommandesApi(sessionToken)
      .then((liste) => {
        if (!annule) setCommandesBrutes(trierCommandes(liste));
      })
      .catch((erreur) => {
        if (annule || erreur?.statut !== 401) return;
        if (expirationSignalee.current) return;

        expirationSignalee.current = true;
        expirationRef.current?.();
      });

    return () => {
      annule = true;
    };
  }, [sessionId, sessionToken]);

  // Polling tant qu'au moins une commande est en attente ou en préparation.
  useEffect(() => {
    if (!sessionToken || !aDesCommandesActives) return undefined;

    const minuterie = window.setInterval(() => {
      if (document.visibilityState === 'visible') {
        rafraichirRef.current?.();
      }
    }, INTERVALLE_RAFRAICHISSEMENT);

    return () => window.clearInterval(minuterie);
  }, [sessionToken, aDesCommandesActives]);

  /**
   * Prévient dès qu'une commande passe à l'étape suivante : la push porte
   * l'avancement du suivi côté client.
   */
  useEffect(() => {
    const courantes = tickets.map((ticket) => ({
      id: ticket.commande.id,
      numero: ticket.commande.numero,
      table: ticket.commande.table?.numero ?? '',
      etape: ticket.suivi.etapeCourante,
    }));

    if (etapesPrecedentes.current) {
      courantes.forEach(({ id, numero, table: numeroTable, etape }) => {
        const precedente = etapesPrecedentes.current.find(
          (element) => element.id === id,
        );

        if (precedente && etape > precedente.etape) {
          afficherNotification({
            titre: `Commande ${numero} — ${libelleEtape(etape)}`,
            corps: `Table ${numeroTable} · votre commande en est à l'étape ${etape} sur 3.`,
            tag: `client-${id}-${etape}`,
          });
        }
      });
    }

    etapesPrecedentes.current = courantes;
  }, [tickets]);

  function changerNoteCommande(valeur) {
    setNoteCommande(valeur);
  }

  async function envoyerCommande() {
    if (envoiEnCours) return;

    const session = sessionRef.current;
    if (!session?.token) {
      afficherToast('Votre session a expiré. Choisissez à nouveau votre table.');
      expirationRef.current?.();
      return;
    }

    if (articlesCommande.length === 0) return;

    setEnvoiEnCours(true);
    setErreurEnvoi('');

    const note = noteCommande.trim();
    const signature = signatureEnvoi(articlesCommande, note);

    // Même panier + même note = même identifiant d'idempotence : un retry
    // après coupure réseau ne crée pas de doublon côté serveur.
    if (requeteEnCours.current.signature !== signature) {
      requeteEnCours.current = { signature, id: genererIdRequete() };
    }

    try {
      const brute = await envoyerCommandeApi({
        token: session.token,
        articles: articlesCommande,
        note,
        clientRequestId: requeteEnCours.current.id,
      });
      const adaptee = adapterCommande(brute);

      setCommandesBrutes((courant) =>
        trierCommandes([
          brute,
          ...courant.filter((commande) => commande.id !== brute.id),
        ]),
      );
      viderPanier();
      setNoteCommande('');
      requeteEnCours.current = { signature: '', id: '' };
      afficherToast(
        `Commande ${adaptee?.numero ?? ''} transmise au serveur`,
      );
      afficherNotification({
        titre: `Commande ${adaptee?.numero ?? ''} en attente`,
        corps: `Table ${table?.numero ?? ''} · votre commande a été transmise en salle.`,
        tag: `client-${brute.id}`,
      });
      naviguer(ECRANS.SUIVI);
      window.scrollTo({ top: 0 });
    } catch (erreur) {
      if (erreur?.statut === 401) {
        expirationRef.current?.();
        return;
      }

      const message =
        erreur?.message ?? "La commande n'a pas pu être envoyée.";
      setErreurEnvoi(message);
      afficherToast(message);
    } finally {
      setEnvoiEnCours(false);
    }
  }

  async function annulerCommande(idCommande) {
    if (annulationEnCours) return;

    const session = sessionRef.current;
    if (!session?.token) {
      expirationRef.current?.();
      return;
    }

    setAnnulationEnCours(idCommande);
    setErreurCommande('');

    try {
      const brute = await annulerCommandeApi(session.token, idCommande);
      setCommandesBrutes((courant) =>
        trierCommandes(
          courant.map((commande) =>
            commande.id === brute.id ? brute : commande,
          ),
        ),
      );
      afficherToast('Commande annulée.');
    } catch (erreur) {
      if (erreur?.statut === 401) {
        expirationRef.current?.();
        return;
      }

      const message = erreur?.message ?? "L'annulation a échoué.";
      setErreurCommande(message);
      afficherToast(message);

      // 409 : la commande n'est plus annulable (le serveur l'a déjà validée).
      if (erreur?.statut === 409) {
        setAnnulationsRefusees((courant) => {
          const suivant = new Set(courant);
          suivant.add(idCommande);
          return suivant;
        });
      }

      // La commande a peut-être changé de statut entre-temps : on resynchronise.
      rafraichirRef.current?.();
    } finally {
      setAnnulationEnCours(null);
    }
  }

  return {
    tickets,
    nbCommandes,
    nbArticlesCommande,
    noteCommande,
    envoiEnCours,
    erreurEnvoi,
    annulationEnCours,
    erreurCommande,
    changerNoteCommande,
    envoyerCommande,
    annulerCommande,
    rafraichirCommandes,
  };
}
