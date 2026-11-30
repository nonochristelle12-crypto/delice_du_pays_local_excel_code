/**
 * Barre d'onglets de l'espace Direction : relie la gestion du menu, la
 * création de plat, les accompagnements, l'historique des livraisons et
 * l'écran Cuisine (KDS). Vue pure : l'onglet actif et le changement
 * viennent du contrôleur.
 */
const ONGLETS = [
  { id: 'menu', libelle: 'Gestion du Menu', icone: 'restaurant_menu' },
  { id: 'creation', libelle: 'Créer un plat', icone: 'add_circle' },
  { id: 'accompagnements', libelle: 'Accompagnements', icone: 'tapas' },
  { id: 'historique', libelle: 'Historique livraisons', icone: 'history' },
  { id: 'kds', libelle: 'Écran Cuisine', icone: 'kitchen' },
];

export default function DirectionOnglets({ ongletActif, onChanger }) {
  return (
    <nav
      className="direction-onglets"
      aria-label="Navigation de l'espace Direction"
    >
      {ONGLETS.map((onglet) => {
        const actif = onglet.id === ongletActif;
        return (
          <button
            key={onglet.id}
            type="button"
            className={`direction-onglet${actif ? ' is-actif' : ''}`}
            onClick={() => onChanger(onglet.id)}
            aria-current={actif ? 'page' : undefined}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              {onglet.icone}
            </span>
            {onglet.libelle}
          </button>
        );
      })}
    </nav>
  );
}
