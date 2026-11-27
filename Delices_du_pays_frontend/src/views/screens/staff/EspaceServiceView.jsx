import '../../../styles/screens/service-staff.css';
import NotificationToggle from '../../components/NotificationToggle';
import AjustementCommandeView from './AjustementCommandeView';
import AppelsView from './AppelsView';
import EncaissementView from './EncaissementView';
import PlanSalleView from './PlanSalleView';
import ValidationCommandeView from './ValidationCommandeView';

function initialesDe(nom = '') {
  return (
    nom
      .split(' ')
      .filter(Boolean)
      .map((mot) => mot[0])
      .slice(0, 2)
      .join('')
      .toUpperCase() || '?'
  );
}

/**
 * Coquille de l'espace service : en-tête, contenu de l'onglet actif,
 * sous-écrans (appels, ajustement) et navigation basse.
 * Les vues restent sans logique métier.
 */
export default function EspaceServiceView({
  session,
  roleSession,
  service,
  notificationsSupportees,
  notificationsActives,
  onBasculerNotifications,
  onOuvrirPersonnel,
}) {
  const {
    ongletService,
    ongletsService,
    sousEcranService,
    prioritesService,
    syntheseService,
    appelService,
    appelsService,
    citationService,
    commandeService,
    commandesAValider,
    presenceConfirmee,
    modeAjustement,
    motifRefus,
    detailsRefus,
    motifsRefus,
    encaissementService,
    commandeEncaissement,
    tablesEncaissement,
    moyensPaiement,
    moyenPaiement,
    montantRecu,
    montantsRapides,
    detailEncaissement,
    changerOngletService,
    ouvrirAppels,
    fermerSousEcran,
    repondreAppel,
    selectionnerCommande,
    verifierTable,
    selectionnerTableEncaissement,
    encaisserTable,
    basculerPresence,
    envoyerEnCuisine,
    supprimerCommandeSansClient,
    ouvrirAjustement,
    changerModeAjustement,
    choisirMotifRefus,
    changerDetailsRefus,
    changerQuantiteArticle,
    supprimerArticle,
    basculerRemplacement,
    ajouterRemplacement,
    validerAjustements,
    refuserCommande,
    changerMoyenPaiement,
    choisirMontantRecu,
    changerMontantRecu,
    basculerDetailEncaissement,
    confirmerEncaissement,
  } = service;

  const ongletActif =
    ongletsService.find((onglet) => onglet.id === ongletService) ??
    ongletsService[0];

  let titre = ongletActif.titre;
  let eyebrow = `Service · ${roleSession?.libelle ?? 'Personnel'}`;

  if (sousEcranService === 'appels') {
    titre = 'Notification';
    eyebrow = 'Service · Appels';
  } else if (sousEcranService === 'ajustement') {
    titre = 'Ajustement';
    eyebrow = `Commande #${commandeService?.id ?? '—'}`;
  }

  return (
    <div className="staff-app">
      <header className="staff-header">
        <div className="staff-header__titre">
          {sousEcranService ? (
            <button
              type="button"
              className="staff-back"
              aria-label="Revenir à l'écran précédent"
              onClick={fermerSousEcran}
            >
              <span className="material-symbols-outlined" aria-hidden="true">
                arrow_back
              </span>
            </button>
          ) : null}

          <div className="staff-header__bloc">
            <span className="eyebrow eyebrow--gold">{eyebrow}</span>
            <h1 className="staff-header__title">{titre}</h1>
          </div>
        </div>

        <div className="staff-header__actions">
          {notificationsSupportees ? (
            <NotificationToggle
              actives={notificationsActives}
              onBasculer={onBasculerNotifications}
            />
          ) : null}

          <button
            type="button"
            className="staff-icon-btn"
            aria-label={`Appels serveur (${syntheseService.appels})`}
            onClick={ouvrirAppels}
          >
            <span className="material-symbols-outlined" aria-hidden="true">
              notifications
            </span>
            {syntheseService.appels > 0 ? (
              <span className="staff-icon-btn__badge">
                {syntheseService.appels}
              </span>
            ) : null}
          </button>

          <button
            type="button"
            className="staff-avatar"
            aria-label="Ouvrir la session du personnel"
            onClick={onOuvrirPersonnel}
          >
            {initialesDe(session?.nom)}
          </button>
        </div>
      </header>

      <main className="staff-main">
        {sousEcranService === 'appels' ? (
          <AppelsView appels={appelsService} onMarquerVu={repondreAppel} />
        ) : sousEcranService === 'ajustement' ? (
          <AjustementCommandeView
            commande={commandeService}
            mode={modeAjustement}
            motifRefus={motifRefus}
            detailsRefus={detailsRefus}
            motifsRefus={motifsRefus}
            onChangerMode={changerModeAjustement}
            onChoisirMotif={choisirMotifRefus}
            onChangerDetails={changerDetailsRefus}
            onChangerQuantite={changerQuantiteArticle}
            onSupprimerArticle={supprimerArticle}
            onBasculerRemplacement={basculerRemplacement}
            onAjouterRemplacement={ajouterRemplacement}
            onValider={validerAjustements}
            onRefuser={refuserCommande}
            onRetour={fermerSousEcran}
          />
        ) : ongletService === 'plan' ? (
          <PlanSalleView
            priorites={prioritesService}
            synthese={syntheseService}
            appel={appelService}
            citation={citationService}
            onRepondreAppel={repondreAppel}
            onVerifier={verifierTable}
            onEncaisser={encaisserTable}
          />
        ) : ongletService === 'commandes' ? (
          <ValidationCommandeView
            commande={commandeService}
            commandes={commandesAValider}
            presence={presenceConfirmee}
            onSelectionnerCommande={selectionnerCommande}
            onBasculerPresence={basculerPresence}
            onEnvoyer={envoyerEnCuisine}
            onAjuster={ouvrirAjustement}
            onSupprimerSansClient={supprimerCommandeSansClient}
            onRetourPlan={() => changerOngletService('plan')}
          />
        ) : (
          <EncaissementView
            encaissement={encaissementService}
            tables={tablesEncaissement}
            commande={commandeEncaissement}
            moyensPaiement={moyensPaiement}
            moyenPaiement={moyenPaiement}
            montantRecu={montantRecu}
            montantsRapides={montantsRapides}
            detailVisible={detailEncaissement}
            onSelectionnerTable={selectionnerTableEncaissement}
            onChoisirMoyen={changerMoyenPaiement}
            onChoisirMontant={choisirMontantRecu}
            onChangerMontant={changerMontantRecu}
            onBasculerDetail={basculerDetailEncaissement}
            onConfirmer={confirmerEncaissement}
            onRetourPlan={() => changerOngletService('plan')}
          />
        )}
      </main>

      <nav className="staff-nav" aria-label="Navigation de l'espace service">
        <div className="staff-nav__inner">
          {ongletsService.map((onglet) => {
            const actif =
              sousEcranService !== 'appels' && onglet.id === ongletService;
            const badge =
              onglet.id === 'commandes'
                ? commandesAValider.length
                : onglet.id === 'encaissements'
                  ? tablesEncaissement.length
                  : 0;

            return (
              <button
                key={onglet.id}
                type="button"
                className={`staff-nav__item${actif ? ' is-active' : ''}`}
                onClick={() => changerOngletService(onglet.id)}
                aria-current={actif ? 'page' : undefined}
                aria-label={
                  badge > 0
                    ? `${onglet.libelle} (${badge} en attente)`
                    : onglet.libelle
                }
              >
                <span className="material-symbols-outlined" aria-hidden="true">
                  {onglet.icone}
                </span>
                <span>{onglet.libelle}</span>
                {badge > 0 ? (
                  <span className="staff-nav__badge" aria-hidden="true">
                    {badge}
                  </span>
                ) : null}
              </button>
            );
          })}
        </div>
      </nav>
    </div>
  );
}
