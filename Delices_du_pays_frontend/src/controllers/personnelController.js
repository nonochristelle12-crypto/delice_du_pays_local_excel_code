import { useState } from 'react';
import {
  ROLES_PERSONNEL,
  authentifierPersonnel,
  chargerSessionPersonnel,
  effacerSessionPersonnel,
  getMembrePersonnel,
  getMembresParRole,
  getRolePersonnel,
  sauvegarderSessionPersonnel,
} from '../models/personnelModel';

/**
 * Contrôleur de la connexion du personnel : rôle, profil, email, mot de
 * passe et session authentifiée par l'API. Aucun rendu ici.
 */
export function usePersonnelController({ masquerInviteInstallation }) {
  const [personnelOuvert, setPersonnelOuvert] = useState(false);
  const [sessionPersonnel, setSessionPersonnel] = useState(() =>
    chargerSessionPersonnel(),
  );
  const [rolePersonnel, setRolePersonnel] = useState('serveur');
  const [membrePersonnelId, setMembrePersonnelId] = useState(
    () => getMembresParRole('serveur')[0]?.id ?? '',
  );
  const [emailPersonnel, setEmailPersonnel] = useState(
    () => getMembresParRole('serveur')[0]?.email ?? '',
  );
  const [motDePassePersonnel, setMotDePassePersonnel] = useState('');
  const [connexionEnCours, setConnexionEnCours] = useState(false);
  const [erreurPersonnel, setErreurPersonnel] = useState('');

  const rolePersonnelActif = getRolePersonnel(rolePersonnel);
  const membresPersonnel = getMembresParRole(rolePersonnel);
  const membrePersonnel = getMembrePersonnel(membrePersonnelId);
  const roleSessionPersonnel = sessionPersonnel
    ? getRolePersonnel(sessionPersonnel.role)
    : null;

  function ouvrirPersonnel() {
    masquerInviteInstallation();
    setMotDePassePersonnel('');
    setErreurPersonnel('');
    setPersonnelOuvert(true);
  }

  function fermerPersonnel() {
    setPersonnelOuvert(false);
    setMotDePassePersonnel('');
    setErreurPersonnel('');
  }

  function changerRolePersonnel(idRole) {
    const role = getRolePersonnel(idRole);
    if (!role) return;

    const membres = getMembresParRole(idRole);
    setRolePersonnel(idRole);
    setMembrePersonnelId(membres[0]?.id ?? '');
    setEmailPersonnel(membres[0]?.email ?? '');
    setMotDePassePersonnel('');
    setErreurPersonnel('');
  }

  function changerMembrePersonnel(idMembre) {
    const membre = getMembrePersonnel(idMembre);
    if (!membre) return;

    setMembrePersonnelId(idMembre);
    setEmailPersonnel(membre.email);
    setMotDePassePersonnel('');
    setErreurPersonnel('');
  }

  function changerEmailPersonnel(valeur) {
    setEmailPersonnel(valeur);
    setErreurPersonnel('');
  }

  function changerMotDePassePersonnel(valeur) {
    setMotDePassePersonnel(valeur);
    setErreurPersonnel('');
  }

  async function connecterPersonnel() {
    if (connexionEnCours) return;

    setConnexionEnCours(true);
    setErreurPersonnel('');

    const resultat = await authentifierPersonnel({
      email: emailPersonnel,
      motDePasse: motDePassePersonnel,
    });

    setConnexionEnCours(false);

    if (!resultat.ok) {
      setErreurPersonnel(resultat.erreur);
      return;
    }

    setSessionPersonnel(resultat.session);
    sauvegarderSessionPersonnel(resultat.session);
    setMotDePassePersonnel('');
    setErreurPersonnel('');
  }

  function deconnecterPersonnel() {
    if (sessionPersonnel) {
      setRolePersonnel(sessionPersonnel.role);
      const membre = getMembrePersonnel(sessionPersonnel.membreId);
      if (membre) {
        setMembrePersonnelId(membre.id);
        setEmailPersonnel(membre.email);
      }
    }

    setSessionPersonnel(null);
    effacerSessionPersonnel();
    setMotDePassePersonnel('');
    setErreurPersonnel('');
  }

  return {
    personnelOuvert,
    sessionPersonnel,
    rolePersonnel: rolePersonnelActif,
    rolesPersonnel: ROLES_PERSONNEL,
    membresPersonnel,
    membrePersonnel,
    membrePersonnelId,
    roleSessionPersonnel,
    emailPersonnel,
    motDePassePersonnel,
    connexionEnCours,
    erreurPersonnel,
    ouvrirPersonnel,
    fermerPersonnel,
    changerRolePersonnel,
    changerMembrePersonnel,
    changerEmailPersonnel,
    changerMotDePassePersonnel,
    connecterPersonnel,
    deconnecterPersonnel,
  };
}
