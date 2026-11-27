import { useEffect, useRef } from 'react';
import logo from '../../assets/Gold_logo_on_black_d35a2bfe.jpg';
import '../../styles/screens/connexion-personnel.css';

function initiales(nom) {
  return nom
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((mot) => mot[0])
    .join('')
    .toUpperCase();
}

/**
 * Écran de connexion du personnel : choix du rôle et du profil, puis email et
 * mot de passe authentifiés par l'API. Vue pure : l'état et l'authentification
 * viennent du contrôleur.
 */
export default function ConnexionPersonnelView({
  ouvert,
  session,
  roleSession,
  roles,
  roleActif,
  membres,
  membre,
  membreId,
  email,
  motDePasse,
  connexionEnCours,
  erreur,
  resume,
  onChangerRole,
  onChangerMembre,
  onChangerEmail,
  onChangerMotDePasse,
  onValider,
  onDeconnecter,
  onFermer,
}) {
  const boutonRetour = useRef(null);
  const actionsRef = useRef({});

  useEffect(() => {
    actionsRef.current = { onFermer };
  }, [onFermer]);

  useEffect(() => {
    if (!ouvert) return undefined;

    boutonRetour.current?.focus();

    function surTouche(evenement) {
      if (evenement.key === 'Escape') {
        actionsRef.current.onFermer();
      }
    }

    const overflowInitial = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    window.addEventListener('keydown', surTouche);

    return () => {
      document.body.style.overflow = overflowInitial;
      window.removeEventListener('keydown', surTouche);
    };
  }, [ouvert]);

  if (!ouvert) return null;

  const eyebrow = session
    ? 'Session ouverte'
    : roleActif?.eyebrow ?? 'Accès réservé';
  const titre = session
    ? `Bonjour, ${session.nom}`
    : roleActif?.titre ?? 'Espace Personnel';
  const sousTitre = session
    ? `${roleSession?.libelle ?? 'Personnel'} · Les Délices du Pays`
    : roleActif?.sousTitre ?? 'Accès réservé au personnel';

  return (
    <div
      className="connexion-personnel"
      role="dialog"
      aria-modal="true"
      aria-labelledby="connexion-titre"
    >
      <div className="connexion-panel">
        <button
          type="button"
          className="connexion-retour"
          onClick={onFermer}
          aria-label="Retour à l'application"
          ref={boutonRetour}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            arrow_back
          </span>
        </button>

        <header className="connexion-header">
          <span className="connexion-logo" aria-hidden="true">
            <img src={logo} alt="" />
          </span>
          <span className="eyebrow eyebrow--gold">{eyebrow}</span>
          <h1 className="connexion-titre" id="connexion-titre">
            {titre}
          </h1>
          <p className="connexion-sous-titre">{sousTitre}</p>
        </header>

        {session ? (
          <>
            {resume ? (
              <>
                <div className="connexion-stats">
                  {resume.stats.map((stat) => (
                    <div className="connexion-stat" key={stat.libelle}>
                      <span className="connexion-stat__value">
                        {stat.valeur}
                      </span>
                      <span className="connexion-stat__label">
                        {stat.libelle}
                      </span>
                    </div>
                  ))}
                </div>

                <p className="connexion-resume">{resume.message}</p>
              </>
            ) : null}

            <div className="connexion-session__actions">
              <button
                type="button"
                className="btn btn--secondary"
                onClick={onDeconnecter}
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  logout
                </span>
                <span>Déconnexion</span>
              </button>

              <button
                type="button"
                className="btn btn--primary"
                onClick={onFermer}
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  check
                </span>
                <span>Fermer</span>
              </button>
            </div>
          </>
        ) : (
          <>
            <div
              className="connexion-roles"
              role="group"
              aria-label="Choisir un espace"
            >
              {roles.map((role) => {
                const actif = role.id === roleActif?.id;

                return (
                  <button
                    key={role.id}
                    type="button"
                    className={`connexion-role${actif ? ' is-selected' : ''}`}
                    aria-pressed={actif}
                    onClick={() => onChangerRole(role.id)}
                  >
                    <span
                      className="material-symbols-outlined connexion-role__icone"
                      aria-hidden="true"
                    >
                      {role.icone}
                    </span>
                    <span className="connexion-role__libelle">
                      {role.libelle}
                    </span>
                  </button>
                );
              })}
            </div>

            <section className="connexion-section">
              <div className="connexion-section__head">
                <span className="connexion-section__titre">
                  Sélectionner votre profil
                </span>
                <span className="connexion-badge">
                  <span className="connexion-badge__dot" aria-hidden="true" />
                  {membres.length} {roleActif?.badge ?? 'en service'}
                </span>
              </div>

              <div
                className={`connexion-profils connexion-profils--${Math.min(
                  membres.length,
                  3,
                )}`}
                role="radiogroup"
                aria-label="Profil du membre du personnel"
              >
                {membres.map((membreRole) => {
                  const actif = membreRole.id === membreId;

                  return (
                    <button
                      key={membreRole.id}
                      type="button"
                      role="radio"
                      aria-checked={actif}
                      className={`connexion-profil${actif ? ' is-selected' : ''}`}
                      onClick={() => onChangerMembre(membreRole.id)}
                    >
                      <span
                        className="connexion-profil__avatar"
                        aria-hidden="true"
                      >
                        {initiales(membreRole.nom)}
                      </span>
                      <span className="connexion-profil__nom">
                        {membreRole.nom}
                      </span>
                      <span className="connexion-profil__poste">
                        {membreRole.poste}
                      </span>
                    </button>
                  );
                })}
              </div>
            </section>

            <form
              className="connexion-form"
              onSubmit={(evenement) => {
                evenement.preventDefault();
                onValider();
              }}
            >
              <label className="connexion-champ">
                <span className="connexion-champ__label">
                  {membre?.nom ?? 'Profil sélectionné'} — Adresse email
                </span>
                <input
                  type="email"
                  name="email"
                  autoComplete="username"
                  inputMode="email"
                  placeholder="prenom@lesdelicesdupays.cm"
                  value={email}
                  onChange={(evenement) => onChangerEmail(evenement.target.value)}
                  required
                />
              </label>

              <label className="connexion-champ">
                <span className="connexion-champ__label">Mot de passe</span>
                <input
                  type="password"
                  name="password"
                  autoComplete="current-password"
                  placeholder="Votre mot de passe"
                  value={motDePasse}
                  onChange={(evenement) =>
                    onChangerMotDePasse(evenement.target.value)
                  }
                  required
                />
              </label>

              <div className="connexion-pin__message">
                {erreur ? (
                  <p className="connexion-pin__erreur" role="alert">
                    {erreur}
                  </p>
                ) : null}
              </div>

              <button
                type="submit"
                className="btn btn--primary connexion-submit"
                disabled={connexionEnCours}
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  {connexionEnCours ? 'progress_activity' : 'login'}
                </span>
                <span>
                  {connexionEnCours ? 'Connexion…' : 'Se connecter'}
                </span>
              </button>

              {import.meta.env.DEV ? (
                <p className="connexion-demo">
                  Démo locale · mot de passe des comptes :{' '}
                  <strong>Delices2026!</strong>
                </p>
              ) : null}
            </form>
          </>
        )}

        <footer className="connexion-footer">
          <span className="connexion-footer__pill">
            <span className="connexion-footer__dot" aria-hidden="true" />
            <span>Serveur local Douala connecté</span>
            <span className="connexion-footer__sep" aria-hidden="true">
              •
            </span>
            <span className="connexion-footer__sync">Sync offline active</span>
          </span>
        </footer>
      </div>
    </div>
  );
}
