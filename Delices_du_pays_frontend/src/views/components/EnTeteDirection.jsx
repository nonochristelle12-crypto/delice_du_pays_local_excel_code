import logo from '../../assets/Gold_logo_on_black_d35a2bfe.jpg';
import DirectionOnglets from './DirectionOnglets';
import '../../styles/components/en-tete-direction.css';

function initiales(nom = '') {
  return (
    nom
      .split(/\s+/)
      .filter(Boolean)
      .slice(0, 2)
      .map((mot) => mot[0])
      .join('')
      .toUpperCase() || '?'
  );
}

/**
 * En-tête commun de l'espace Direction (Gestion du menu, création de plat,
 * accompagnements, historique). Vue pure : seule la session, l'onglet actif
 * et l'ouverture du panneau personnel viennent du contrôleur.
 */
export default function EnTeteDirection({
  session,
  onOuvrirPersonnel,
  ongletActif,
  onChangerOnglet,
  titre = 'Les Délices du Pays · Création & Gestion du Menu',
}) {
  return (
    <header className="direction-header">
      <div className="direction-marque">
        <span className="direction-marque__logo" aria-hidden="true">
          <img src={logo} alt="" />
        </span>
        <span className="direction-marque__titre">{titre}</span>
      </div>

      <div className="direction-outils">
        <span className="direction-reseau">
          <span className="direction-reseau__point" aria-hidden="true" />
          Réseau local actif
        </span>
        <button
          type="button"
          className="direction-avatar"
          aria-label="Ouvrir la session du personnel"
          onClick={onOuvrirPersonnel}
        >
          {initiales(session?.nom)}
        </button>
      </div>

      {onChangerOnglet ? (
        <DirectionOnglets
          ongletActif={ongletActif}
          onChanger={onChangerOnglet}
        />
      ) : null}
    </header>
  );
}
