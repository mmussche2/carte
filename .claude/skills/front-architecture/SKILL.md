---
name: front-architecture
description: Conventions du front Angular (front/). À utiliser pour créer ou ranger un composant, un modèle, un service ou un style, ou pour refactorer l'arborescence de front/src/app.
allowed-tools: Read Glob Grep Edit Write Bash
---

# Architecture du front (Angular, composants standalone)

Code dans `front/src/app`. API du back : `API_URL` dans `api.ts` (jamais d'URL en dur ailleurs).

## Arborescence

```
app/
  app.ts, app.config.ts, api.ts      composant racine, providers, constante d'URL
  models/                            un fichier par interface + index.ts (barrel)
  auth/                              auth.ts (service), auth.interceptor.ts
    login/                           composant
  map/                               composant
  circonscription-detail/            composant
  controverse-form/                  composant
styles.css                           styles globaux (variables, .btn)
```

## Règles

1. **Un composant = un répertoire à lui**, à la racine de `app/` (ou sous le dossier de sa feature s'il en a une, comme `auth/login/`). Pas de dossier du même nom imbriqué (`map/map/`), pas de composant enfant rangé dans le dossier de son parent.
2. **Trois fichiers par composant** : `nom.ts`, `nom.html`, `nom.css` (`templateUrl` et `styleUrl`). Jamais de `template:` ni `styles:` inline. Le test `nom.spec.ts` est dans le même dossier.
3. **Services, intercepteurs, constantes** : fichiers à plat dans leur dossier de feature (`auth/auth.ts`), pas dans un dossier par fichier.
4. **Modèles** : `models/`, un fichier par interface (`controverse.ts`, `depute.ts`...) et `index.ts` qui les réexporte avec `export type`. On importe toujours `from '../models'`.
5. **Composants** : standalone, `ChangeDetectionStrategy.OnPush`, `inject()` plutôt que constructeur, signaux (`signal`, `input`, `input.required`, `output`). Un composant enfant reçoit ses données en `input` et signale par `output` : il ne modifie pas l'état du parent.
6. **Sélecteur** préfixé `app-`, nom de classe `NomComponent`.

## UI

- **Boutons** : classes globales `btn` + `btn-primary` (action principale) ou `btn-secondary` (annuler), définies dans `styles.css` avec des variables CSS. Un bouton `:disabled` est grisé automatiquement. Ne pas redéfinir ces couleurs dans un composant.
- **Champ obligatoire** : classe `required` sur le libellé, astérisque rouge via `::after`. Le bouton de validation est `[disabled]="form.invalid || busy()"`.
- **Formulaires** : `ReactiveFormsModule` avec `nonNullable`, validations identiques à celles du back (`@Valid` du DTO `request`). Erreur API affichée dans un `role="alert"`, la popup reste ouverte.
- **Popup** : overlay `position: fixed`, `role="dialog"` `aria-modal="true"`, se ferme sur succès et sur « Annuler ».
- **Repliable** : élément natif `<details>/<summary>`.
- **Droits** : une action d'écriture n'est visible que si `auth.isLoggedIn()` (le back exige ADMIN pour tout POST/PUT/PATCH/DELETE).
- **Libellés** : « casserole » remplace « controverse » dans les textes affichés ; les identifiants de code et l'API gardent « controverse ».

## Appels API

Via `HttpClient`, URL `${API_URL}/...`. Le Bearer est ajouté par `authInterceptor`, ne pas le gérer à la main. Après une écriture réussie, mettre à jour les données locales plutôt que tout recharger.

## Vérifier

```
cd front
npx ng build
npx ng test --no-watch
```

Le build signale un dépassement de budget du bundle (OpenLayers) : sans rapport avec un changement de composant.

## Checklist

- [ ] Un répertoire par composant, avec `.ts`, `.html`, `.css`
- [ ] Aucun template ni style inline
- [ ] Interfaces dans `models/`, importées via `'../models'`
- [ ] Boutons en `btn btn-primary` / `btn btn-secondary`
- [ ] Imports relatifs corrigés après tout déplacement (grep des anciens chemins)
- [ ] `ng build` et `ng test` passent

## i18n (@angular/localize, langue source : français)

- Tout texte affiché passe par i18n : attribut `i18n="@@page.cle"` dans les templates (`i18n-placeholder`, `i18n-aria-label` pour les attributs), ``$localize`:@@page.cle:Texte` `` dans le TypeScript. Identifiants `@@` explicites, préfixés par le composant.
- Les données venant de l'API (noms, résumés, statuts de casseroles) ne sont pas traduites.
- Après avoir ajouté ou modifié un texte : `npm run i18n:extract` (met à jour `src/locale/messages.json`). Pour une nouvelle langue : copier ce fichier en `messages.<locale>.json`, traduire les valeurs de `translations`, déclarer la locale dans `angular.json` (`i18n.locales`) puis activer `localize` au build ; nginx doit alors servir chaque locale sous son préfixe.
