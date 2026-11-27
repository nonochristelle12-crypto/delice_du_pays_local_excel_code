import { useEffect, useRef } from 'react';
import '../../styles/install-prompt.css';

const ETAPES_PAR_PLATEFORME = {
  ios: [
    'Touchez l’icône Partager dans la barre de Safari.',
    'Choisissez « Sur l’écran d’accueil », puis « Ajouter ».',
  ],
  android: [
    'Ouvrez le menu du navigateur (⋮).',
    'Touchez « Installer l’application » ou « Ajouter à l’écran d’accueil ».',
  ],
  desktop: [
    'Cliquez sur l’icône d’installation dans la barre d’adresse.',
    'Confirmez avec « Installer ».',
  ],
};

/**
 * Invitation à installer la PWA. Aucune logique métier : l'état, la
 * plateforme et les actions viennent du contrôleur.
 */
export default function InstallPrompt({
  ouvert,
  plateforme,
  etapesVisibles,
  onInstaller,
  onFermer,
  onPlusTard,
}) {
  const boutonFermer = useRef(null);
  const fermerRef = useRef(onPlusTard);

  useEffect(() => {
    fermerRef.current = onPlusTard;
  }, [onPlusTard]);

  useEffect(() => {
    if (!ouvert) return undefined;

    boutonFermer.current?.focus();

    function fermerAvecEchap(evenement) {
      if (evenement.key === 'Escape') fermerRef.current();
    }

    const overflowInitial = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', fermerAvecEchap);

    return () => {
      document.body.style.overflow = overflowInitial;
      window.removeEventListener('keydown', fermerAvecEchap);
    };
  }, [ouvert]);

  if (!ouvert) return null;

  const etapes =
    ETAPES_PAR_PLATEFORME[plateforme] ?? ETAPES_PAR_PLATEFORME.desktop;
  const afficherEtapes = etapesVisibles;
  const invitationTerminee = etapesVisibles;

  return (
    <div className="install-prompt">
      <button
        type="button"
        className="install-prompt__backdrop"
        onClick={onPlusTard}
        aria-label="Fermer l’invitation"
        tabIndex={-1}
      />

      <section
        className="install-sheet"
        role="dialog"
        aria-modal="true"
        aria-labelledby="titre-installation"
        aria-describedby="texte-installation"
      >
        <span className="install-sheet__grabber" aria-hidden="true" />

        <button
          type="button"
          className="install-sheet__close"
          onClick={onPlusTard}
          aria-label="Fermer l’invitation"
          ref={boutonFermer}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            close
          </span>
        </button>

        <div className="install-sheet__head">
          <img
            className="install-sheet__icon"
            src="/icons/icon-192.png"
            alt=""
            width="64"
            height="64"
          />
          <span className="eyebrow eyebrow--gold">Application mobile</span>
          <h2 className="install-sheet__title" id="titre-installation">
            Emportez Délices du Pays
          </h2>
          <p className="install-sheet__text" id="texte-installation">
            Installez l’application pour commander plus vite et suivre votre
            repas en un geste, même sans connexion.
          </p>
        </div>

        <ul className="install-sheet__benefits">
          <li>
            <span className="material-symbols-outlined" aria-hidden="true">
              home
            </span>
            <span>Accès direct depuis l’écran d’accueil</span>
          </li>
          <li>
            <span className="material-symbols-outlined" aria-hidden="true">
              fullscreen
            </span>
            <span>Plein écran, sans barre d’adresse</span>
          </li>
          <li>
            <span className="material-symbols-outlined" aria-hidden="true">
              cloud_off
            </span>
            <span>Carte et commandes disponibles hors connexion</span>
          </li>
        </ul>

        {afficherEtapes ? (
          <div className="install-sheet__steps">
            <p className="install-sheet__steps-title">
              Installation en 2 étapes
            </p>
            <ol>
              {etapes.map((etape, index) => (
                <li key={etape}>
                  <span className="install-sheet__step-number">
                    {index + 1}
                  </span>
                  <span>{etape}</span>
                </li>
              ))}
            </ol>
          </div>
        ) : null}

        <button
          type="button"
          className="btn btn--primary btn--block install-sheet__cta"
          onClick={invitationTerminee ? onFermer : onInstaller}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            {invitationTerminee ? 'check' : 'install_mobile'}
          </span>
          <span>
            {invitationTerminee ? 'J’ai compris' : 'Télécharger l’application'}
          </span>
        </button>

        <button
          type="button"
          className="install-sheet__later"
          onClick={onPlusTard}
        >
          Plus tard
        </button>
      </section>
    </div>
  );
}
