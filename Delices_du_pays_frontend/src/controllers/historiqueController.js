import { useState } from 'react';
import {
  PERIODES_HISTORIQUE,
  SERVEURS_HISTORIQUE,
  TRIS_HISTORIQUE,
  ZONES_HISTORIQUE,
  getTicketParId,
  getTicketsFiltres,
  getTicketsHistorique,
  messageArchivage,
} from '../models/historiqueModel';

/**
 * Contrôleur de l'historique des commandes livrées : flux de tickets,
 * recherche, filtres (période, zone, serveur), tri et fiche d'archivage
 * détaillée. Aucun rendu ici.
 */
export function useHistoriqueController({ afficherToast }) {
  const [tickets] = useState(() => getTicketsHistorique());
  const [recherche, setRecherche] = useState('');
  const [periode, setPeriode] = useState('aujourdhui');
  const [zone, setZone] = useState('toutes');
  const [serveur, setServeur] = useState('tous');
  const [tri, setTri] = useState('recent');
  const [ticketSelectionneId, setTicketSelectionneId] = useState(
    () => tickets[0]?.id ?? null,
  );

  const ticketsFiltres = getTicketsFiltres(tickets, {
    recherche,
    periode,
    zone,
    serveur,
    tri,
  });
  const ticketSelectionne =
    getTicketParId(tickets, ticketSelectionneId) ?? ticketsFiltres[0] ?? null;

  function changerRecherche(valeur) {
    setRecherche(valeur);
  }

  function changerPeriode(id) {
    if (!PERIODES_HISTORIQUE.some((element) => element.id === id)) return;
    setPeriode(id);
  }

  function changerZone(id) {
    if (!ZONES_HISTORIQUE.some((element) => element.id === id)) return;
    setZone(id);
  }

  function changerServeur(id) {
    if (!SERVEURS_HISTORIQUE.some((element) => element.id === id)) return;
    setServeur(id);
  }

  function changerTri(id) {
    setTri(id === 'ancien' ? 'ancien' : 'recent');
  }

  function inspecterTicket(id) {
    setTicketSelectionneId(id);
  }

  function rappelerTicket() {
    afficherToast(messageArchivage('rappeler'));
  }

  function exporterRapport() {
    afficherToast(messageArchivage('export'));
  }

  function imprimerBonDeTable(ticket) {
    afficherToast(`${messageArchivage('bon')} ${ticket?.numero ?? ''}`.trim());
  }

  function reimprimerRecu() {
    afficherToast(messageArchivage('recu'));
  }

  function annulerArchivage() {
    afficherToast(messageArchivage('annuler'));
  }

  return {
    ticketsFiltres,
    ticketSelectionne,
    recherche,
    periode,
    zone,
    serveur,
    tri,
    periodes: PERIODES_HISTORIQUE,
    zones: ZONES_HISTORIQUE,
    serveurs: SERVEURS_HISTORIQUE,
    tris: TRIS_HISTORIQUE,
    changerRecherche,
    changerPeriode,
    changerZone,
    changerServeur,
    changerTri,
    inspecterTicket,
    rappelerTicket,
    exporterRapport,
    imprimerBonDeTable,
    reimprimerRecu,
    annulerArchivage,
  };
}
