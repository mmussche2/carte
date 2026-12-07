---
name: back-architecture
description: Architecture en couches du back Spring Boot (back/). À utiliser pour ranger ou refactorer les classes dans les bons packages (controller, service, mapper, repository, entity, dto, security, config, exception), ou pour créer proprement une nouvelle feature (endpoint, entité, service).
allowed-tools: Read Glob Grep Edit Write Bash
---

# Architecture du back (par couche)

Package racine : `fr.carte.back` (dans `back/src/main/java/fr/carte/back`). Tests dans `back/src/test/java/fr/carte/back`, même découpage de packages.

## Architecture cible

```
fr.carte.back
  BackApplication          (seule classe à la racine)
  controller/              @RestController, rien d'autre
  service/                 logique métier, @Service @Transactional(readOnly = true)
  client/                  appels à des API externes (ex. Claude) ; reçoit et renvoie des types simples / DTO
  mapper/                  entités -> DTO
  repository/              interfaces Spring Data
  entity/                  entités JPA
  dto/                     records exposés par l'API
  security/                authentification, tokens, SecurityConfig
  config/                  WebConfig et autres @Configuration
  exception/               GlobalExceptionHandler et exceptions métier
```

## Règles de dépendance

- `controller` -> `service` -> `repository`. Jamais de repository dans un controller.
- `service` -> `client` pour tout appel externe ; jamais `controller` -> `client`. Un `client` ne touche ni repository ni entité : le service lui passe des valeurs simples ou des DTO et garde la transaction (pas d'appel réseau long dans une transaction).
- Les traitements planifiés (`@Scheduled`) vivent dans un `service` ; ce qui est coûteux ou externe est désactivé par défaut (`@ConditionalOnProperty`), pour que tests et CI n'aient besoin d'aucune clé.
- Le controller ne manipule que des DTO et des types simples. Aucune entité JPA ne sort du service (évite `LazyInitializationException`, cf. `spring.jpa.open-in-view=false`).
- Le mapper est appelé par le service, dans la transaction : tout ce qu'il lit doit être chargé (`@EntityGraph`, `join fetch`).
- Pagination : paginer sur les identifiants, puis charger le graphe avec `findByCodeIn` (voir `CirconscriptionService.parDepartement`), pour ne pas paginer en mémoire.
- `dto` et `entity` ne dépendent d'aucune autre couche.

## Procédure : refactorer l'existant

1. **Inventaire** : `Glob back/src/main/java/fr/carte/back/*.java`. Tout ce qui est à la racine sauf `BackApplication` doit être déplacé. Associer chaque classe à sa couche : `*Controller` -> controller, `*Service` -> service, `*Mapper` -> mapper, `WebConfig` -> config, `GlobalExceptionHandler` -> exception.
2. **Plan** : présenter à l'utilisateur la liste « classe -> package cible » et attendre son accord avant de déplacer quoi que ce soit.
3. **Déplacement** : `git mv` pour conserver l'historique, puis corriger la ligne `package` et les imports. Ajouter les imports devenus nécessaires entre couches (une classe du même package n'en avait pas besoin avant).
4. **Visibilité** : une classe, un constructeur ou une méthode à visibilité package ne sera plus accessible depuis un autre package. Les passer en `public` seulement si nécessaire.
5. **Références** : chercher l'ancien nom complet (`fr.carte.back.NomClasse`) avec Grep dans `src/`, `application.properties` et les tests. Ignorer `back/target/` (régénéré). Déplacer les tests dans le package miroir.
6. **Vérification** : `cd back && ./mvnw test`. Le scan des composants part de `fr.carte.back`, donc les sous-packages restent détectés.
7. Ne mélanger aucune autre modification au déplacement (commit de refactor séparé).

## Procédure : nouvelle feature

1. `entity/` : entité JPA, relations en `LAZY`.
2. `repository/` : requêtes avec `@EntityGraph` ou `join fetch` pour ce que le mapper lit.
3. `dto/` : record immuable.
4. `mapper/` : conversion entité -> DTO.
5. `service/` : orchestre repository + mapper, `@Transactional(readOnly = true)` ; écriture en `@Transactional` seulement sur la méthode concernée.
6. `controller/` : route sous `/api`, validation des paramètres (`@Positive`, `@DecimalMin`...), retour DTO ou `ResponseEntity.of(Optional)`.
7. Tests : service (`*ServiceTests`), controller (`*ControllerTests` avec MockMvc), sécurité si la route est protégée.

## Checklist avant de terminer

- [ ] Aucune classe métier à la racine hormis `BackApplication`
- [ ] Aucune entité dans une signature de controller
- [ ] Aucun repository injecté dans un controller
- [ ] Chargements nécessaires au mapper couverts par un graphe ou un fetch
- [ ] `./mvnw test` passe
