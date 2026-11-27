import { useEffect, useState } from 'react';
import {
  getInviteInstallation,
  marquerApplicationInstallee,
  reporterInviteInstallation,
} from '../models/installationModel';

/**
 * Contrôleur de l'invitation d'installation PWA : détection de l'invite
 * native, ouverture/fermeture du panneau et installation.
 */
export function useInstallationController({ afficherToast }) {
  const [installation, setInstallation] = useState(() =>
    getInviteInstallation(),
  );
  const [inviteInstallation, setInviteInstallation] = useState(false);
  const [inviteNative, setInviteNative] = useState(null);
  const [etapesInstallation, setEtapesInstallation] = useState(false);

  // Chrome/Android propose une installation native : on conserve l'événement
  // pour le déclencher au clic sur « Télécharger l'application ».
  useEffect(() => {
    function capterInviteNative(evenement) {
      evenement.preventDefault();
      setInviteNative(evenement);
    }

    function surApplicationInstallee() {
      marquerApplicationInstallee();
      setInstallation((courant) => ({
        ...courant,
        estInstallee: true,
        doitProposer: false,
      }));
      setInviteNative(null);
      setInviteInstallation(false);
      setEtapesInstallation(false);
      afficherToast('Délices du Pays est installé sur cet appareil');
    }

    window.addEventListener('beforeinstallprompt', capterInviteNative);
    window.addEventListener('appinstalled', surApplicationInstallee);

    return () => {
      window.removeEventListener('beforeinstallprompt', capterInviteNative);
      window.removeEventListener('appinstalled', surApplicationInstallee);
    };
  }, [afficherToast]);

  // Invitation automatique, uniquement si l'app n'est pas installée et que
  // l'utilisateur ne l'a pas reportée récemment.
  useEffect(() => {
    if (!installation.doitProposer) return undefined;

    const minuteur = window.setTimeout(
      () => setInviteInstallation(true),
      2200,
    );
    return () => window.clearTimeout(minuteur);
  }, [installation.doitProposer]);

  function ouvrirInviteInstallation() {
    setEtapesInstallation(false);
    setInviteInstallation(true);
  }

  function fermerInviteInstallation() {
    reporterInviteInstallation();
    setEtapesInstallation(false);
    setInviteInstallation(false);
    setInstallation((courant) => ({ ...courant, doitProposer: false }));
  }

  /**
   * Masque l'invitation sans la marquer comme refusée : utilisée quand un
   * autre panneau (connexion du personnel) prend le dessus.
   */
  function masquerInviteInstallation() {
    setInviteInstallation(false);
  }

  async function installerApplication() {
    if (!inviteNative) {
      setEtapesInstallation(true);
      return;
    }

    const invite = inviteNative;
    let minuteur;

    // Certains navigateurs exposent l'invite native sans jamais résoudre le
    // choix (ou l'utilisateur laisse la boîte ouverte) : on bascule alors vers
    // les instructions manuelles plutôt que de laisser le bouton sans effet.
    const secours = new Promise((resolve) => {
      minuteur = window.setTimeout(() => resolve(null), 1600);
    });

    try {
      invite.prompt();
      const choix = await Promise.race([invite.userChoice, secours]);
      window.clearTimeout(minuteur);

      if (choix?.outcome === 'accepted') {
        // « appinstalled » finalise l'état ; ce garde-fou couvre les
        // navigateurs qui ne l'émettent pas.
        marquerApplicationInstallee();
        setInstallation((courant) => ({
          ...courant,
          estInstallee: true,
          doitProposer: false,
        }));
        setInviteNative(null);
        setInviteInstallation(false);
        return;
      }

      if (choix) {
        setInviteNative(null);
      } else {
        setEtapesInstallation(true);
      }
    } catch {
      window.clearTimeout(minuteur);
      setEtapesInstallation(true);
    }
  }

  return {
    installation,
    inviteInstallation,
    etapesInstallation,
    ouvrirInviteInstallation,
    fermerInviteInstallation,
    masquerInviteInstallation,
    installerApplication,
  };
}
