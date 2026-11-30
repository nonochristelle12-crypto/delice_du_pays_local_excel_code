import { ECRANS, useAppController } from './controllers/appController';
import './styles/app-shell.css';
import AppHeader from './views/components/AppHeader';
import BottomNav from './views/components/BottomNav';
import ComplementsPrompt from './views/components/ComplementsPrompt';
import InstallPrompt from './views/components/InstallPrompt';
import Toast from './views/components/Toast';
import AccueilView from './views/screens/AccueilView';
import ChoixTableView from './views/screens/ChoixTableView';
import CommandeView from './views/screens/CommandeView';
import ConnexionPersonnelView from './views/screens/ConnexionPersonnelView';
import MenuView from './views/screens/MenuView';
import PlatView from './views/screens/PlatView';
import SuiviView from './views/screens/SuiviView';
import EspaceServiceView from './views/screens/staff/EspaceServiceView';
import AccompagnementsView from './views/screens/staff/AccompagnementsView';
import CreationPlatView from './views/screens/staff/CreationPlatView';
import GestionMenuView from './views/screens/staff/GestionMenuView';
import HistoriqueView from './views/screens/staff/HistoriqueView';
import KdsView from './views/screens/staff/KdsView';

function EcranCourant({ app }) {
  if (app.ecran === ECRANS.TABLE) {
    return (
      <ChoixTableView
        tables={app.tables}
        tableSelectionnee={app.tableSelectionnee}
        tableActuelle={app.table}
        confirmationChangement={app.confirmationChangement}
        sessionPersonnel={app.sessionPersonnel}
        roleSessionPersonnel={app.roleSessionPersonnel}
        ouvertureEnCours={app.sessionEtat.chargement}
        erreurSession={app.sessionEtat.erreur}
        onSelectionner={app.selectionnerTable}
        onConfirmer={app.confirmerTable}
        onConfirmerChangement={app.confirmerChangementTable}
        onAnnulerChangement={app.annulerChangementTable}
        onOuvrirPersonnel={app.ouvrirPersonnel}
      />
    );
  }

  if (app.ecran === ECRANS.ACCUEIL) {
    return (
      <AccueilView
        table={app.table}
        plats={app.platsSignature}
        onChangerTable={app.retourSelectionTable}
        onOuvrirMenu={app.ouvrirMenu}
        onAppelerServeur={app.appelerServeur}
        onOuvrirPlat={app.ouvrirPlat}
        onAjouter={app.ouvrirComplements}
      />
    );
  }

  if (app.ecran === ECRANS.MENU) {
    return (
      <MenuView
        groupes={app.groupesMenu}
        groupeActif={app.groupeMenu}
        categorieActive={app.categorieMenu}
        affichage={app.affichageMenu}
        plats={app.platsMenu}
        quantites={app.quantitesPanier}
        nbArticles={app.nbArticles}
        total={app.totalPanier}
        onChangerGroupe={app.changerGroupeMenu}
        onChangerCategorie={app.changerCategorieMenu}
        onChangerAffichage={app.changerAffichageMenu}
        onAjouter={app.ouvrirComplements}
        onRetirer={app.retirerPlat}
        onOuvrirPlat={app.ouvrirPlat}
        onCommander={() => app.naviguer(ECRANS.PANIER)}
      />
    );
  }

  if (app.ecran === ECRANS.PLAT) {
    return (
      <PlatView
        plat={app.platOuvert}
        quantite={app.quantiteDetail}
        accompagnement={app.accompagnement}
        piment={app.piment}
        optionsSelectionnees={app.optionsDetail}
        noteChef={app.noteChef}
        estFavori={app.platFavori}
        accompagnements={app.accompagnements}
        niveauxPiment={app.niveauxPiment}
        libelleRetour={
          app.ecranRetourPlat === ECRANS.ACCUEIL ? 'Accueil' : 'Menu'
        }
        onRetour={app.fermerPlat}
        onPartager={app.partagerPlat}
        onBasculerFavori={app.basculerFavori}
        onChangerAccompagnement={app.changerAccompagnement}
        onChangerPiment={app.changerPiment}
        onBasculerOption={app.basculerOptionDetail}
        onChangerNote={app.changerNote}
        onIncrementer={app.incrementerQuantiteDetail}
        onDecrementer={app.decrementerQuantiteDetail}
        onAjouter={app.ajouterPlatDetail}
      />
    );
  }

  if (app.ecran === ECRANS.PANIER) {
    return (
      <CommandeView
        articles={app.articlesCommande}
        total={app.totalPanier}
        note={app.noteCommande}
        envoiEnCours={app.envoiEnCours}
        erreurEnvoi={app.erreurEnvoi}
        onChangerNote={app.changerNoteCommande}
        onIncrementer={app.incrementerPlatCommande}
        onDecrementer={app.retirerPlatCommande}
        onSupprimer={app.supprimerPlatCommande}
        onEnvoyer={app.envoyerCommande}
        onParcourirMenu={app.ouvrirMenu}
      />
    );
  }

  return (
    <SuiviView
      tickets={app.tickets}
      annulationEnCours={app.annulationEnCours}
      erreurCommande={app.erreurCommande}
      onAnnulerCommande={app.annulerCommande}
      onParcourirMenu={app.ouvrirMenu}
    />
  );
}

/**
 * Composition de l'application : le contrôleur fournit l'état et les actions,
 * les vues ne font que rendre les props.
 */
export default function App() {
  const app = useAppController();
  const espaceService = Boolean(app.sessionPersonnel);
  const espaceCuisine = app.roleSessionPersonnel?.id === 'cuisinier';
  const espaceDirection = app.roleSessionPersonnel?.id === 'gerant';
  const afficherKds = espaceCuisine || (espaceDirection && app.vueCuisine);
  const afficherDirection = espaceDirection && !app.vueCuisine;
  const ongletsDirection = espaceDirection
    ? app.changerOngletDirection
    : undefined;

  return (
    <div
      className={`app-shell${espaceService ? ' app-shell--staff' : ''}${
        afficherKds ? ' app-shell--kds' : ''
      }${afficherDirection ? ' app-shell--direction' : ''}`}
    >
      {espaceService ? (
        afficherKds ? (
          <KdsView
            session={app.sessionPersonnel}
            kds={app.kds}
            notificationsSupportees={app.notificationsSupportees}
            notificationsActives={app.notificationsActives}
            onBasculerNotifications={app.basculerNotifications}
            onOuvrirPersonnel={app.ouvrirPersonnel}
            ongletActif={espaceDirection ? 'kds' : undefined}
            onChangerOnglet={ongletsDirection}
          />
        ) : espaceDirection ? (
          app.ecranDirection === 'creation' ? (
            <CreationPlatView
              session={app.sessionPersonnel}
              creation={app.creationPlat}
              onOuvrirPersonnel={app.ouvrirPersonnel}
              onRetour={app.retourGestionMenu}
              ongletActif={app.ecranDirection}
              onChangerOnglet={ongletsDirection}
            />
          ) : app.ecranDirection === 'accompagnements' ? (
            <AccompagnementsView
              session={app.sessionPersonnel}
              accompagnements={app.accompagnementsGestion}
              onOuvrirPersonnel={app.ouvrirPersonnel}
              ongletActif={app.ecranDirection}
              onChangerOnglet={ongletsDirection}
            />
          ) : app.ecranDirection === 'historique' ? (
            <HistoriqueView
              session={app.sessionPersonnel}
              historique={app.historique}
              onOuvrirPersonnel={app.ouvrirPersonnel}
              ongletActif={app.ecranDirection}
              onChangerOnglet={ongletsDirection}
            />
          ) : (
            <GestionMenuView
              session={app.sessionPersonnel}
              menu={app.menuGestion}
              onOuvrirPersonnel={app.ouvrirPersonnel}
              onCreerPlat={app.ouvrirCreationPlat}
              ongletActif={app.ecranDirection}
              onChangerOnglet={ongletsDirection}
            />
          )
        ) : (
          <EspaceServiceView
            session={app.sessionPersonnel}
            roleSession={app.roleSessionPersonnel}
            service={app.service}
            notificationsSupportees={app.notificationsSupportees}
            notificationsActives={app.notificationsActives}
            onBasculerNotifications={app.basculerNotifications}
            onOuvrirPersonnel={app.ouvrirPersonnel}
          />
        )
      ) : (
        <>
          <AppHeader
            table={app.table}
            installation={app.installation}
            notificationsSupportees={app.notificationsSupportees}
            notificationsActives={app.notificationsActives}
            onOuvrirTable={app.retourSelectionTable}
            onAppelerServeur={app.appelerServeur}
            onBasculerNotifications={app.basculerNotifications}
            onInstallerApplication={app.ouvrirInviteInstallation}
          />

          <main className="app-main">
            <EcranCourant app={app} />
          </main>

          <BottomNav
            ecranActif={
              app.ecran === ECRANS.PLAT ? app.ecranRetourPlat : app.ecran
            }
            nbArticles={app.nbArticles}
            tableConfirmee={app.tableConfirmee}
            onNaviguer={app.naviguer}
          />
        </>
      )}

      <InstallPrompt
        ouvert={app.inviteInstallation && !espaceService}
        plateforme={app.installation.plateforme}
        etapesVisibles={app.etapesInstallation}
        onInstaller={app.installerApplication}
        onFermer={app.fermerInviteInstallation}
        onPlusTard={app.fermerInviteInstallation}
      />

      <ComplementsPrompt
        plat={app.platComplement}
        quantite={app.quantiteComplement}
        accompagnement={app.accompagnementComplement}
        piment={app.pimentComplement}
        optionsSelectionnees={app.optionsComplement}
        note={app.noteComplement}
        accompagnements={app.accompagnements}
        niveauxPiment={app.niveauxPiment}
        onChangerAccompagnement={app.changerAccompagnementComplement}
        onChangerPiment={app.changerPimentComplement}
        onBasculerOption={app.basculerOptionComplement}
        onChangerNote={app.changerNoteComplement}
        onIncrementer={app.incrementerQuantiteComplement}
        onDecrementer={app.decrementerQuantiteComplement}
        onAjouter={app.ajouterPlatComplement}
        onFermer={app.fermerComplements}
      />

      <ConnexionPersonnelView
        ouvert={app.personnelOuvert}
        session={app.sessionPersonnel}
        roleSession={app.roleSessionPersonnel}
        roles={app.rolesPersonnel}
        roleActif={app.rolePersonnel}
        membres={app.membresPersonnel}
        membre={app.membrePersonnel}
        membreId={app.membrePersonnelId}
        email={app.emailPersonnel}
        motDePasse={app.motDePassePersonnel}
        connexionEnCours={app.connexionEnCours}
        erreur={app.erreurPersonnel}
        resume={app.resumePersonnel}
        onChangerRole={app.changerRolePersonnel}
        onChangerMembre={app.changerMembrePersonnel}
        onChangerEmail={app.changerEmailPersonnel}
        onChangerMotDePasse={app.changerMotDePassePersonnel}
        onValider={app.connecterPersonnel}
        onDeconnecter={app.deconnecterPersonnel}
        onFermer={app.fermerPersonnel}
      />

      <Toast toast={app.toast} onFermer={app.fermerToast} />
    </div>
  );
}
