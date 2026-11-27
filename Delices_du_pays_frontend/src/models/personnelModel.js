/**
 * Modèle « personnel » — rôles, équipe et session authentifiée.
 *
 * L'authentification passe désormais par l'API réelle
 * (`POST /api/auth/login`). Le jeton JWT est conservé en `sessionStorage`
 * (jamais en `localStorage`) et purgé à son expiration.
 */

import { ErreurApi, post } from './apiClient';

export const ROLES_PERSONNEL = Object.freeze([
  Object.freeze({
    id: 'serveur',
    libelle: 'Serveur',
    description: 'Salle & service',
    icone: 'room_service',
    eyebrow: 'Service en salle & brigade',
    titre: 'Espace Serveur',
    sousTitre: 'Accès réservé au personnel en service',
    badge: 'en service',
  }),
  Object.freeze({
    id: 'cuisinier',
    libelle: 'Cuisinier',
    description: 'Cuisine & dressage',
    icone: 'soup_kitchen',
    eyebrow: 'Cuisine & dressage',
    titre: 'Espace Cuisine',
    sousTitre: 'Accès réservé à la brigade',
    badge: 'en cuisine',
  }),
  Object.freeze({
    id: 'gerant',
    libelle: 'Gérant',
    description: 'Direction & pilotage',
    icone: 'admin_panel_settings',
    eyebrow: 'Direction & pilotage',
    titre: 'Espace Direction',
    sousTitre: 'Accès réservé à la direction',
    badge: 'à la direction',
  }),
]);

/**
 * Profils proposés dans l'écran de connexion, alignés sur les comptes de
 * démonstration du backend (`DataInitializer`).
 */
export const MEMBRES_PERSONNEL = Object.freeze([
  Object.freeze({
    id: 'paul',
    nom: 'Paul Ndzana',
    role: 'serveur',
    poste: 'Rang A',
    email: 'serveur1@lesdelicesdupays.cm',
  }),
  Object.freeze({
    id: 'mireille',
    nom: 'Mireille Tchoumi',
    role: 'serveur',
    poste: 'Salle principale',
    email: 'serveur2@lesdelicesdupays.cm',
  }),
  Object.freeze({
    id: 'jean-claude',
    nom: 'Jean-Claude Fotso',
    role: 'cuisinier',
    poste: 'Cuisine & dressage',
    email: 'cuisinier1@lesdelicesdupays.cm',
  }),
  Object.freeze({
    id: 'estelle',
    nom: 'Estelle Nkoulou',
    role: 'cuisinier',
    poste: 'Pâtisserie & desserts',
    email: 'cuisinier2@lesdelicesdupays.cm',
  }),
  Object.freeze({
    id: 'admin',
    nom: 'Admin Délices',
    role: 'gerant',
    poste: 'Direction & pilotage',
    email: 'admin@lesdelicesdupays.cm',
  }),
]);

/** Correspondance entre les rôles de l'API et ceux de l'interface. */
const ROLES_API = Object.freeze({
  ADMIN: 'gerant',
  SERVER: 'serveur',
  COOK: 'cuisinier',
});

const CLE_PERSONNEL = 'delices-personnel';
const DUREE_SESSION = 12 * 60 * 60 * 1000;

export function getRolePersonnel(idRole) {
  return ROLES_PERSONNEL.find((role) => role.id === idRole) ?? null;
}

export function getMembrePersonnel(idMembre) {
  return MEMBRES_PERSONNEL.find((membre) => membre.id === idMembre) ?? null;
}

export function getMembrePersonnelParEmail(email) {
  const recherche = String(email ?? '').trim().toLowerCase();
  return (
    MEMBRES_PERSONNEL.find(
      (membre) => membre.email.toLowerCase() === recherche,
    ) ?? null
  );
}

export function getMembresParRole(idRole) {
  return MEMBRES_PERSONNEL.filter((membre) => membre.role === idRole);
}

export function compterMembresParRole(idRole) {
  return MEMBRES_PERSONNEL.filter((membre) => membre.role === idRole).length;
}

export function roleDepuisApi(roleApi) {
  return ROLES_API[String(roleApi ?? '').toUpperCase()] ?? 'serveur';
}

function messageErreurAuthentification(erreur) {
  if (erreur instanceof ErreurApi) {
    if (erreur.statut === 401) {
      return 'Email ou mot de passe incorrect.';
    }
    if (erreur.statut === 400) {
      return 'Vérifiez votre email et votre mot de passe.';
    }
    return erreur.message;
  }

  return "La connexion au serveur a échoué. Réessayez dans un instant.";
}

/**
 * Authentifie un membre du personnel auprès de l'API.
 * Renvoie `{ ok, session }` ou `{ ok: false, erreur }`.
 */
export async function authentifierPersonnel({ email, motDePasse }) {
  const emailNettoye = String(email ?? '').trim();

  if (!emailNettoye) {
    return { ok: false, erreur: 'Saisissez votre adresse email.' };
  }

  if (!motDePasse) {
    return { ok: false, erreur: 'Saisissez votre mot de passe.' };
  }

  try {
    const reponse = await post('/api/auth/login', {
      email: emailNettoye,
      password: motDePasse,
    });

    const utilisateur = reponse?.user ?? {};
    const role = roleDepuisApi(utilisateur.role);
    const roleInfo = getRolePersonnel(role);
    const membre = getMembrePersonnelParEmail(
      utilisateur.email ?? emailNettoye,
    );

    return {
      ok: true,
      session: {
        membreId: membre?.id ?? utilisateur.id ?? emailNettoye,
        email: utilisateur.email ?? emailNettoye,
        nom: utilisateur.fullName ?? membre?.nom ?? 'Personnel',
        role,
        roleLibelle: roleInfo?.libelle ?? 'Personnel',
        connecteLe: Date.now(),
        token: reponse?.accessToken ?? '',
        expiresAt: reponse?.expiresAt ?? null,
        mustChangePassword: Boolean(utilisateur.mustChangePassword),
      },
    };
  } catch (erreur) {
    return { ok: false, erreur: messageErreurAuthentification(erreur) };
  }
}

function estSessionValide(session) {
  if (
    !session ||
    typeof session.membreId !== 'string' ||
    typeof session.nom !== 'string' ||
    typeof session.role !== 'string' ||
    typeof session.token !== 'string' ||
    session.token.length === 0
  ) {
    return false;
  }

  const expiration = Date.parse(session.expiresAt ?? '');
  if (Number.isFinite(expiration)) {
    return expiration > Date.now();
  }

  return (
    Number.isFinite(session.connecteLe) &&
    Date.now() - session.connecteLe < DUREE_SESSION
  );
}

export function chargerSessionPersonnel() {
  try {
    const brut = window.sessionStorage.getItem(CLE_PERSONNEL);
    if (!brut) return null;

    const session = JSON.parse(brut);
    if (!estSessionValide(session)) {
      window.sessionStorage.removeItem(CLE_PERSONNEL);
      return null;
    }

    return session;
  } catch {
    return null;
  }
}

export function sauvegarderSessionPersonnel(session) {
  try {
    window.sessionStorage.setItem(CLE_PERSONNEL, JSON.stringify(session));
  } catch {
    /* Stockage de session indisponible : la session reste en mémoire. */
  }
}

export function effacerSessionPersonnel() {
  try {
    window.sessionStorage.removeItem(CLE_PERSONNEL);
  } catch {
    /* Rien à nettoyer. */
  }
}
