import EnTeteDirection from '../../components/EnTeteDirection';
import '../../../styles/screens/historique.css';
import { formatPrix } from '../../../models/platModel';
import { METRIQUES_HISTORIQUE } from '../../../models/historiqueModel';

function CarteKpi({ libelle, icone, ton, valeur, unite, pied, piedTon }) {
  return (
    <div className="histo-kpi">
      <div className="histo-kpi__tete">
        <span className="histo-kpi__libelle">{libelle}</span>
        <span
          className={`material-symbols-outlined histo-kpi__icone histo-kpi__icone--${ton}`}
          aria-hidden="true"
        >
          {icone}
        </span>
      </div>
      <div className="histo-kpi__valeur-ligne">
        <span className="histo-kpi__valeur">{valeur}</span>
        {unite ? <span className={`histo-kpi__unite histo-kpi__unite--${ton}`}>{unite}</span> : null}
      </div>
      <p className={`histo-kpi__pied histo-kpi__pied--${piedTon}`}>{pied}</p>
    </div>
  );
}

function CarteTicket({ ticket, actif, onInspecter, onImprimerBon }) {
  return (
    <article className={`histo-ticket${actif ? ' is-actif' : ''}`}>
      <div className="histo-ticket__tete">
        <div className="histo-ticket__ident">
          <span className="histo-ticket__numero">{ticket.numero}</span>
          <span className="histo-ticket__table">
            {ticket.table} • {ticket.zoneLibelle}
          </span>
          <span className="histo-ticket__serveur">
            <span className="material-symbols-outlined" aria-hidden="true">
              badge
            </span>
            {ticket.serveur}
          </span>
        </div>
        <div className="histo-ticket__montants">
          <span className="histo-ticket__statut">
            <span className="histo-ticket__point" aria-hidden="true" />
            {ticket.statutLibelle}
          </span>
          <span className="histo-ticket__total">{ticket.totalAffiche}</span>
        </div>
      </div>

      <div className="histo-ticket__articles">
        {ticket.articles.map((article) => (
          <div key={`${ticket.id}-${article.nom}`} className="histo-article">
            <span className="histo-article__quantite">{article.quantite}x</span>
            <div className="histo-article__infos">
              <p className="histo-article__nom">{article.nom}</p>
              {article.accompagnements ? (
                <p className="histo-article__accomp">
                  Accompagnements : {article.accompagnements}
                </p>
              ) : null}
              {article.note ? (
                <span className="histo-article__note">{article.note}</span>
              ) : null}
            </div>
            <span className="histo-article__prix">{article.prixAffiche}</span>
          </div>
        ))}
      </div>

      <div className="histo-ticket__pied">
        <div className="histo-tracker">
          <span className="material-symbols-outlined" aria-hidden="true">
            route
          </span>
          <span>
            Commandé <strong>{ticket.suivi.commande}</strong>
          </span>
          <span aria-hidden="true">→</span>
          <span>
            Cuisine <strong>{ticket.suivi.cuisine}</strong>
          </span>
          <span aria-hidden="true">→</span>
          <span>
            Livré <strong>{ticket.suivi.livre}</strong>
          </span>
          <span className="histo-tracker__duree">{ticket.suivi.duree}</span>
        </div>

        <div className="histo-ticket__actions">
          <button
            type="button"
            className="histo-btn histo-btn--bon"
            onClick={() => onImprimerBon(ticket)}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              print
            </span>
            Bon de table
          </button>
          <button
            type="button"
            className={`histo-btn histo-btn--inspecter${
              actif ? ' is-actif' : ''
            }`}
            onClick={() => onInspecter(ticket.id)}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              visibility
            </span>
            Inspecter
          </button>
        </div>
      </div>
    </article>
  );
}

function FicheArchivage({ ticket, onReimprimerRecu, onAnnulerArchivage }) {
  if (!ticket) {
    return (
      <aside className="histo-fiche histo-fiche--vide">
        <span className="material-symbols-outlined" aria-hidden="true">
          receipt_long
        </span>
        <p>Sélectionnez un ticket livré pour afficher sa fiche d’archivage.</p>
      </aside>
    );
  }

  return (
    <aside className="histo-fiche">
      <div className="histo-fiche__entete">
        <div>
          <span className="eyebrow eyebrow--gold">Fiche d’archivage détaillée</span>
          <h2 className="histo-fiche__titre">Ticket {ticket.numero}</h2>
        </div>
        <span className="histo-fiche__sceau" aria-hidden="true">
          <span className="material-symbols-outlined">check</span>
        </span>
      </div>

      <div className="histo-fiche__meta">
        <div className="histo-meta">
          <span className="histo-meta__label">Table &amp; Salon</span>
          <span className="histo-meta__valeur">
            {ticket.table} ({ticket.zoneLibelle})
          </span>
        </div>
        <div className="histo-meta">
          <span className="histo-meta__label">Serveur attitré</span>
          <span className="histo-meta__valeur">
            {ticket.serveur} ({ticket.rang})
          </span>
        </div>
        <div className="histo-meta">
          <span className="histo-meta__label">Couverts</span>
          <span className="histo-meta__valeur">
            {ticket.couverts} convives
          </span>
        </div>
        <div className="histo-meta">
          <span className="histo-meta__label">Règlement</span>
          <span className="histo-meta__valeur">{ticket.reglement}</span>
        </div>
      </div>

      <div className="histo-fiche__section">
        <span className="histo-fiche__section-titre">
          Cycle de vie &amp; horodatage cuisine
        </span>
        <ol className="histo-timeline">
          {ticket.timeline.map((etape, index) => (
            <li
              key={etape.libelle}
              className={`histo-etape${etape.final ? ' is-final' : ''}`}
            >
              <span className="histo-etape__puce">
                {etape.final ? '✓' : index + 1}
              </span>
              <span className="histo-etape__libelle">{etape.libelle}</span>
              <span className="histo-etape__heure">{etape.heure}</span>
            </li>
          ))}
        </ol>
      </div>

      <div className="histo-brigade">
        <span className="histo-fiche__section-titre">
          Performance postes cuisine
        </span>
        {ticket.performance.map((poste) => (
          <div key={poste.libelle} className="histo-poste">
            <div className="histo-poste__ligne">
              <span className="histo-poste__libelle">{poste.libelle}</span>
              <span className={`histo-poste__valeur histo-poste__valeur--${poste.ton}`}>
                {poste.valeur}
              </span>
            </div>
            <div className="histo-poste__barre">
              <span
                className={`histo-poste__remplissage histo-poste__remplissage--${poste.ton}`}
                style={{ width: `${poste.pourcentage}%` }}
              />
            </div>
          </div>
        ))}
      </div>

      <div className="histo-fiche__actions">
        <button
          type="button"
          className="histo-btn histo-btn--recu"
          onClick={onReimprimerRecu}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            receipt_long
          </span>
          Réimprimer le reçu client
        </button>
        <button
          type="button"
          className="histo-btn histo-btn--annuler"
          onClick={onAnnulerArchivage}
        >
          <span className="material-symbols-outlined" aria-hidden="true">
            undo
          </span>
          Annuler l’archivage (Retour KDS)
        </button>
      </div>
    </aside>
  );
}

/**
 * Espace Direction — Historique des Commandes Livrées.
 * Vue pure : le flux de tickets, les filtres et la fiche d'archivage
 * viennent du contrôleur.
 */
export default function HistoriqueView({
  session,
  historique,
  onOuvrirPersonnel,
  ongletActif,
  onChangerOnglet,
}) {
  const {
    ticketsFiltres,
    ticketSelectionne,
    recherche,
    periode,
    zone,
    serveur,
    tri,
    periodes,
    zones,
    serveurs,
    tris,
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
  } = historique;

  const triActif = tris.find((element) => element.id === tri) ?? tris[0];

  return (
    <div className="direction-app">
      <EnTeteDirection
        session={session}
        onOuvrirPersonnel={onOuvrirPersonnel}
        ongletActif={ongletActif}
        onChangerOnglet={onChangerOnglet}
      />

      <main className="histo-main">
        <section className="histo-entete">
          <div className="histo-entete__bloc">
            <span className="eyebrow eyebrow--gold">
              03 / Archives &amp; Historique du Service
            </span>
            <h1 className="histo-entete__titre">
              Historique des Commandes Livrées
            </h1>
            <p className="histo-entete__texte">
              Traçabilité complète des envois en salle, temps de préparation en
              brigade et tickets servis — Service du jour &amp; archives
              gastronomiques.
            </p>
          </div>

          <div className="histo-entete__actions">
            <button
              type="button"
              className="histo-btn histo-btn--rappel"
              onClick={rappelerTicket}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                history
              </span>
              Rappeler un ticket en cuisine
            </button>
            <button
              type="button"
              className="histo-btn histo-btn--export"
              onClick={exporterRapport}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                ios_share
              </span>
              Exporter le rapport (CSV / PDF)
            </button>
          </div>
        </section>

        <section className="histo-kpis">
          <CarteKpi
            libelle="Total commandes livrées"
            icone="check_circle"
            ton="sage"
            valeur={METRIQUES_HISTORIQUE.total}
            unite="tickets"
            pied="100% complétées sans rejet"
            piedTon="sage"
          />
          <CarteKpi
            libelle="Temps moyen préparation"
            icone="timer"
            ton="gold"
            valeur={METRIQUES_HISTORIQUE.tempsMoyen}
            unite="min / ticket"
            pied="Objectif < 20 min respecté (−4 min)"
            piedTon="sage"
          />
          <CarteKpi
            libelle="Chiffre d’affaires livré"
            icone="payments"
            ton="gold"
            valeur={formatPrix(METRIQUES_HISTORIQUE.chiffre)}
            unite="FCFA"
            pied="Service du déjeuner & début dîner"
            piedTon="muted"
          />
          <CarteKpi
            libelle="Taux cloche & service"
            icone="room_service"
            ton="gold"
            valeur={`${METRIQUES_HISTORIQUE.tauxService}%`}
            unite="Excellence"
            pied="0 réclamation en salle aujourd’hui"
            piedTon="muted"
          />
        </section>

        <section className="histo-filtres">
          <div className="histo-filtres__ligne">
            <div className="histo-recherche">
              <span
                className="material-symbols-outlined histo-recherche__icone"
                aria-hidden="true"
              >
                search
              </span>
              <input
                id="histo-recherche"
                name="recherche"
                className="histo-recherche__champ"
                type="search"
                value={recherche}
                onChange={(evenement) => changerRecherche(evenement.target.value)}
                placeholder="Rechercher par n° de ticket (#TK-...), table, plat ou serveur..."
                aria-label="Rechercher un ticket livré"
              />
            </div>

            <div className="histo-periodes">
              {periodes.map((element) => {
                const actif = element.id === periode;
                return (
                  <button
                    key={element.id}
                    type="button"
                    className={`histo-periode${actif ? ' is-actif' : ''}`}
                    onClick={() => changerPeriode(element.id)}
                    aria-pressed={actif}
                  >
                    {element.libelle}
                  </button>
                );
              })}
            </div>
          </div>

          <div className="histo-filtres__chips">
            <div className="histo-chips">
              <span className="histo-chips__legende">Zones :</span>
              {zones.map((element) => {
                const actif = element.id === zone;
                return (
                  <button
                    key={element.id}
                    type="button"
                    className={`histo-chip${actif ? ' is-actif' : ''}`}
                    onClick={() => changerZone(element.id)}
                    aria-pressed={actif}
                  >
                    {element.libelle}
                  </button>
                );
              })}
            </div>

            <div className="histo-chips">
              <span className="histo-chips__legende">Serveurs :</span>
              {serveurs.map((element) => {
                const actif = element.id === serveur;
                return (
                  <button
                    key={element.id}
                    type="button"
                    className={`histo-chip histo-chip--serveur${
                      actif ? ' is-actif' : ''
                    }`}
                    onClick={() => changerServeur(element.id)}
                    aria-pressed={actif}
                  >
                    {element.libelle}
                  </button>
                );
              })}
            </div>

            <div className="histo-tri">
              <span className="histo-chips__legende">Trier :</span>
              <button
                type="button"
                className="histo-tri__bouton"
                onClick={() =>
                  changerTri(tri === 'recent' ? 'ancien' : 'recent')
                }
              >
                {triActif.libelle}
                <span className="material-symbols-outlined" aria-hidden="true">
                  {tri === 'recent' ? 'arrow_downward' : 'arrow_upward'}
                </span>
              </button>
            </div>
          </div>
        </section>

        <div className="histo-espace">
          <section className="histo-flux">
            {ticketsFiltres.length === 0 ? (
              <div className="histo-vide">
                <span className="material-symbols-outlined" aria-hidden="true">
                  search_off
                </span>
                <p className="histo-vide__titre">
                  Aucun ticket livré ne correspond
                </p>
                <p className="histo-vide__texte">
                  Essayez de modifier la période, la zone ou le serveur.
                </p>
              </div>
            ) : (
              ticketsFiltres.map((ticket) => (
                <CarteTicket
                  key={ticket.id}
                  ticket={ticket}
                  actif={ticket.id === ticketSelectionne?.id}
                  onInspecter={inspecterTicket}
                  onImprimerBon={imprimerBonDeTable}
                />
              ))
            )}

            <div className="histo-pagination">
              <span className="histo-pagination__texte">
                Affichage de {METRIQUES_HISTORIQUE.affiches} sur{' '}
                {METRIQUES_HISTORIQUE.total} commandes livrées aujourd’hui
              </span>
              <div className="histo-pagination__pages">
                <button
                  type="button"
                  className="histo-pagination__nav"
                  disabled
                  aria-label="Page précédente"
                >
                  <span className="material-symbols-outlined" aria-hidden="true">
                    chevron_left
                  </span>
                </button>
                <button
                  type="button"
                  className="histo-pagination__page is-actif"
                  aria-current="page"
                >
                  1
                </button>
                <button type="button" className="histo-pagination__page">
                  2
                </button>
                <button type="button" className="histo-pagination__page">
                  3
                </button>
                <button
                  type="button"
                  className="histo-pagination__nav"
                  aria-label="Page suivante"
                >
                  <span className="material-symbols-outlined" aria-hidden="true">
                    chevron_right
                  </span>
                </button>
              </div>
            </div>
          </section>

          <div className="histo-aside">
            <FicheArchivage
              ticket={ticketSelectionne}
              onReimprimerRecu={reimprimerRecu}
              onAnnulerArchivage={annulerArchivage}
            />

            <div className="histo-chef">
              <span className="histo-chef__vignette" aria-hidden="true">
                <span className="material-symbols-outlined">restaurant</span>
              </span>
              <div className="histo-chef__infos">
                <span className="eyebrow eyebrow--gold">Chef de cuisine</span>
                <p className="histo-chef__nom">Brigade « Sawa Gastronomie »</p>
                <p className="histo-chef__note">
                  Cadence optimale : 100% dans les temps de service.
                </p>
              </div>
            </div>
          </div>
        </div>
      </main>

      <footer className="direction-pied">
        <span>
          Les Délices du Pays · Système Cuisine &amp; Service • Akwa, Douala
        </span>
        <span>Serveur local POS v2.4</span>
      </footer>
    </div>
  );
}
