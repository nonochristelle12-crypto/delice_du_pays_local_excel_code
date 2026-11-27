/**
 * Modèle du menu : récupération de la carte publique et adaptation de la
 * réponse du backend vers la forme utilisée par l'interface.
 *
 * La carte reste disponible hors-ligne : si l'API échoue, le catalogue de
 * démonstration de `platModel` est conservé.
 */

import crevettes from '../assets/images/crevettes.jpg';
import feuille from '../assets/images/feuille.jpg';
import jus from '../assets/images/jus.jpg';
import poisson from '../assets/images/poisson.jpg';
import poulet from '../assets/images/poulet.jpg';
import { get } from './apiClient';
import { remplacerCatalogue } from './platModel';

const IMAGES = Object.freeze({ crevettes, feuille, jus, poisson, poulet });

const CATEGORIES_BOISSON = /boisson|breuvage|jus|nectar|cocktail/;

function normaliser(texte) {
  return String(texte ?? '')
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '')
    .toLowerCase();
}

function slugifier(texte) {
  return normaliser(texte)
    .replace(/[^a-z0-9]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

/**
 * Les photos du backend ne sont pas encore servies (`/images/dishes/*.jpg`
 * renvoie 404). On choisit une image locale cohérente en attendant, sans
 * casser l'affichage. `imageUrl` est conservée pour le jour où le back les
 * servira.
 */
function choisirImage(nom, categorie) {
  const texte = normaliser(`${nom} ${categorie}`);

  if (/crevette|avocat|salade/.test(texte)) return IMAGES.crevettes;
  if (/poisson|bar|soupe|mer|crevette/.test(texte)) return IMAGES.poisson;
  if (/poulet|soya|boeuf|viande|brochette|grillade/.test(texte)) {
    return IMAGES.poulet;
  }
  if (/jus|bissap|gingembre|boisson|biere|eau|nectar|cocktail/.test(texte)) {
    return IMAGES.jus;
  }
  return IMAGES.feuille;
}

function libelleBadge(slug) {
  const badges = {
    entrees: 'Entrée',
    plats: 'Plat',
    boissons: 'Breuvage',
    desserts: 'Dessert',
  };

  return badges[slug] ?? 'Carte';
}

/**
 * Transforme `{ categories: [{ category, dishes: [{ dish, options }] }] }`
 * en `{ plats, groupes }` exploitables par les vues.
 */
export function adapterMenu(donnees) {
  const categories = Array.isArray(donnees?.categories)
    ? donnees.categories
    : [];

  const plats = [];
  const categoriesPlat = [];
  const categoriesBoisson = [];

  for (const entree of categories) {
    const categorie = entree?.category ?? {};
    const nomCategorie = categorie.name ?? 'Carte';
    const slug = slugifier(nomCategorie) || 'carte';
    const estBoisson = CATEGORIES_BOISSON.test(normaliser(nomCategorie));
    const listeCategories = estBoisson ? categoriesBoisson : categoriesPlat;

    if (!listeCategories.some((item) => item.id === slug)) {
      listeCategories.push({ id: slug, libelle: nomCategorie });
    }

    for (const element of entree?.dishes ?? []) {
      const dish = element?.dish;
      if (!dish?.id) continue;

      const allergenes = Array.isArray(dish.allergens)
        ? dish.allergens.filter(Boolean)
        : [];

      plats.push({
        id: dish.id,
        nom: dish.name ?? 'Plat',
        prix: Number(dish.price) || 0,
        description: dish.description ?? '',
        descriptionLongue: dish.description ?? '',
        region: nomCategorie,
        ingredients: [],
        allergenes: allergenes.length
          ? allergenes.join(', ')
          : 'Aucun allergène majeur.',
        categorie: slug,
        type: estBoisson ? 'boisson' : 'plat',
        badge: libelleBadge(slug),
        badgeVariante: 'or',
        badgeMenu: libelleBadge(slug),
        badgeMenuVariante: estBoisson ? 'crimson' : 'or',
        note: 'Fait maison',
        noteVariante: 'or',
        temps: estBoisson ? '5 min' : '20 min',
        image: choisirImage(dish.name, nomCategorie),
        imageUrl: dish.imageUrl ?? null,
        options: (element?.options ?? []).map((option) => ({
          id: option.id,
          nom: option.name ?? 'Option',
          extraPrix: Number(option.extraPrice) || 0,
        })),
        signature: false,
      });
    }
  }

  // Faute de champ « signature » côté API, les trois premiers plats salés
  // mettent en avant la maison sur l'accueil.
  const platsSales = plats.filter((plat) => plat.type !== 'boisson');
  const misEnAvant = (platsSales.length ? platsSales : plats).slice(0, 3);
  const idsMisEnAvant = new Set(misEnAvant.map((plat) => plat.id));

  for (const plat of plats) {
    plat.signature = idsMisEnAvant.has(plat.id);
  }

  const groupes = [];

  if (categoriesPlat.length) {
    groupes.push({
      id: 'plats',
      libelle: 'Plats Chauds & Mets',
      categories: [{ id: 'tous', libelle: 'Tous les mets' }, ...categoriesPlat],
    });
  }

  if (categoriesBoisson.length) {
    groupes.push({
      id: 'boissons',
      libelle: 'Boissons & Nectars',
      categories: [
        { id: 'tous', libelle: 'Tous les breuvages' },
        ...categoriesBoisson,
      ],
    });
  }

  return { plats, groupes };
}

/**
 * Charge la carte publiée depuis l'API et remplace le catalogue courant.
 * Renvoie `{ plats, groupes }`. En cas d'échec, le catalogue de démonstration
 * reste en place et l'erreur est propagée à l'appelant.
 */
export async function chargerMenu({ signal } = {}) {
  const donnees = await get('/api/menu', { signal });
  const { plats, groupes } = adapterMenu(donnees);

  if (!plats.length) {
    throw new Error("La carte renvoyée par le serveur est vide.");
  }

  remplacerCatalogue(plats, groupes);

  return { plats, groupes };
}
