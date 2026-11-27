import { useState } from 'react';
import {
  ETATS_KDS,
  FILTRES_KDS,
  colonneSuivante,
  getColonnesKds,
  getEtatsKds,
  getLegendeKds,
  getMetriquesKds,
  getTicketsKds,
} from '../models/kdsModel';

/**
 * Contrôleur du KDS (Kitchen Display System) : filtres catégorie et état,
 * flux des tickets et avancement d'une colonne à l'autre. Aucun rendu ici.
 */
export function useKdsController({ afficherToast }) {
  const [tickets, setTickets] = useState(() => getTicketsKds());
  const [filtreKds, setFiltreKds] = useState('tous');
  const [etatKds, setEtatKds] = useState('tous');
  const [dernierSorti, setDernierSorti] = useState(null);

  const colonnesKds = getColonnesKds(tickets, filtreKds, etatKds);
  const etatsKds = getEtatsKds(tickets);
  const metriquesKds = getMetriquesKds(tickets);
  const legendeKds = getLegendeKds(tickets);

  function changerFiltreKds(id) {
    if (!FILTRES_KDS.some((filtre) => filtre.id === id)) return;
    setFiltreKds(id);
  }

  function changerEtatKds(id) {
    if (!ETATS_KDS.some((etat) => etat.id === id)) return;
    setEtatKds(id);
  }

  /**
   * Fait avancer un ticket d'une colonne.
   * Renvoie le ticket déplacé, ou `null` si rien n'a bougé.
   */
  function avancerTicket(id) {
    const actuel = tickets.find((ticket) => ticket.id === id);
    if (!actuel) return null;

    const cible = colonneSuivante(actuel.colonne);
    if (!cible) return null;

    setTickets((courant) =>
      courant.map((ticket) =>
        ticket.id === id ? { ...ticket, colonne: cible } : ticket,
      ),
    );

    return { ...actuel, colonne: cible };
  }

  function lancerPreparation(id) {
    const ticket = avancerTicket(id);
    if (!ticket) return;

    afficherToast(
      `${id} — Table ${ticket.numero} lancée en préparation.`,
    );
  }

  function marquerPretPasse(id) {
    const ticket = avancerTicket(id);
    if (!ticket) return;

    afficherToast(
      `${id} — Table ${ticket.numero} prête au passe, à clocher.`,
    );
  }

  /** Le ticket quitte le flux : la table est servie en salle. */
  function servirEnSalle(id) {
    const ticket = tickets.find((element) => element.id === id);
    if (!ticket) return;

    setTickets((courant) =>
      courant.filter((element) => element.id !== id),
    );
    setDernierSorti(ticket);
    afficherToast(`${id} — Table ${ticket.numero} servie en salle.`);
  }

  function rappelerDernier() {
    if (!dernierSorti) {
      afficherToast('Aucun ticket sorti à rappeler pour le moment.');
      return;
    }

    const rappele = { ...dernierSorti, colonne: 'pret_passe', minutes: 0 };
    setTickets((courant) => [rappele, ...courant]);
    setDernierSorti(null);
    afficherToast(
      `${rappele.id} — Table ${rappele.numero} rappelé au passe.`,
    );
  }

  function sonnerTicket() {
    afficherToast('Sonnerie envoyée au passe : ticket suivant à clocher.');
  }

  return {
    filtresKds: FILTRES_KDS,
    filtreKds,
    etatsKds,
    etatKds,
    colonnesKds,
    metriquesKds,
    legendeKds,
    changerFiltreKds,
    changerEtatKds,
    lancerPreparation,
    marquerPretPasse,
    servirEnSalle,
    rappelerDernier,
    sonnerTicket,
  };
}
