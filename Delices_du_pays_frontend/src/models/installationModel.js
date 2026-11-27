/**
 * Installation de l'application (PWA) : détection de l'appareil, état
 * d'installation et report de l'invitation. Aucun JSX dans ce modèle.
 */
export const CLE_INSTALLATION = 'delices-installation';

// L'invitation automatique ne revient pas avant 7 jours après un refus.
const DELAI_RELANCE = 7 * 24 * 60 * 60 * 1000;

function lireEtat() {
  try {
    const brut = window.localStorage.getItem(CLE_INSTALLATION);
    if (!brut) return { refusLe: 0, installee: false };

    const etat = JSON.parse(brut);
    const refusLe = Number(etat?.refusLe);

    return {
      refusLe: Number.isFinite(refusLe) ? refusLe : 0,
      installee: etat?.installee === true,
    };
  } catch {
    return { refusLe: 0, installee: false };
  }
}

function ecrireEtat(etat) {
  try {
    window.localStorage.setItem(CLE_INSTALLATION, JSON.stringify(etat));
  } catch {
    /* Stockage indisponible : l'invitation reste fonctionnelle en mémoire. */
  }
}

/**
 * iPhone/iPad (y compris iPadOS qui se présente comme un Mac tactile),
 * Android ou ordinateur.
 */
export function detecterPlateforme() {
  if (typeof navigator === 'undefined') return 'desktop';

  const agent = navigator.userAgent ?? '';
  const estIOS =
    /iPad|iPhone|iPod/.test(agent) ||
    (/Macintosh/.test(agent) && (navigator.maxTouchPoints ?? 0) > 1);

  if (estIOS) return 'ios';
  if (/Android/.test(agent)) return 'android';
  return 'desktop';
}

/**
 * Vrai si l'application tourne déjà en mode installé (fenêtre autonome) ou
 * si elle a été installée lors d'une visite précédente.
 */
export function estApplicationInstallee() {
  if (typeof window === 'undefined') return false;

  const autonome = window.matchMedia?.('(display-mode: standalone)')?.matches;
  return (
    Boolean(autonome) ||
    window.navigator.standalone === true ||
    lireEtat().installee
  );
}

/**
 * État complet de l'invitation : plateforme, installation et droit de
 * relancer automatiquement le popup.
 */
export function getInviteInstallation({ maintenant = Date.now() } = {}) {
  const etat = lireEtat();
  const estInstallee = estApplicationInstallee();

  return {
    estInstallee,
    plateforme: detecterPlateforme(),
    doitProposer:
      !estInstallee &&
      (!etat.refusLe || maintenant - etat.refusLe >= DELAI_RELANCE),
  };
}

export function reporterInviteInstallation(maintenant = Date.now()) {
  ecrireEtat({ ...lireEtat(), refusLe: maintenant });
}

export function marquerApplicationInstallee() {
  ecrireEtat({ ...lireEtat(), installee: true, refusLe: 0 });
}
