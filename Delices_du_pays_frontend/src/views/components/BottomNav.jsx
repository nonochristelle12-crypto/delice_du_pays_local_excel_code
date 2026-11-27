const ONGLETS = Object.freeze([
  { id: 'accueil', libelle: 'Accueil', icone: 'restaurant' },
  { id: 'table', libelle: 'Table', icone: 'table_restaurant' },
  { id: 'menu', libelle: 'Menu', icone: 'menu_book' },
  { id: 'panier', libelle: 'Commande', icone: 'shopping_bag' },
  { id: 'suivi', libelle: 'Suivi', icone: 'concierge' },
]);

/**
 * Navigation principale basse — 5 onglets.
 * « Commande » reste masqué tant qu'aucune table n'a été confirmée.
 */
export default function BottomNav({
  ecranActif,
  nbArticles = 0,
  tableConfirmee = false,
  onNaviguer,
}) {
  const ongletsVisibles = ONGLETS.filter(
    (onglet) => onglet.id !== 'panier' || tableConfirmee,
  );

  return (
    <nav className="bottom-nav" aria-label="Navigation principale">
      <div className="bottom-nav__inner">
        {ongletsVisibles.map((onglet) => {
          const actif = ecranActif === onglet.id;

          return (
            <button
              key={onglet.id}
              type="button"
              className={`nav-item${actif ? ' nav-item--active' : ''}`}
              onClick={() => onNaviguer(onglet.id)}
              aria-current={actif ? 'page' : undefined}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                {onglet.icone}
              </span>
              <span>{onglet.libelle}</span>
              {onglet.id === 'panier' && nbArticles > 0 ? (
                <span className="nav-badge">{nbArticles}</span>
              ) : null}
            </button>
          );
        })}
      </div>
    </nav>
  );
}
