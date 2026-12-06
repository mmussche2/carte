# Fiche de révision Spring (entretien)

Réflexe à l'oral : **nommer le mécanisme**, répondre à la question posée, finir par le « pourquoi » ou la solution.

## 1. Cœur : IoC, DI, beans
- **IoC** = principe : le conteneur (`ApplicationContext`) crée et pilote les objets. **DI** = technique : il injecte les dépendances.
- Injection **par constructeur** : champs `final`, objet toujours valide, tests sans Spring (`new Service(mock)`), cycles détectés au démarrage.
- Stéréotypes : `@Component` (générique), `@Service` (sémantique seulement), `@Repository` (+ **traduction d'exceptions** en `DataAccessException`), `@Controller` / `@RestController` (= `@Controller` + `@ResponseBody`).
- **Scopes** : `singleton` (défaut, **un par contexte**), `prototype`, `request`, `session`, `application`. Un bean `request` ou `prototype` injecté dans un singleton exige un **proxy de scope** (`@RequestScope`).
- Un singleton doit être **sans état** (ou immuable) : plusieurs threads l'utilisent en parallèle.

## 2. Auto-configuration
- Boot lit le **classpath** et applique des classes d'auto-configuration **conditionnelles** : `@ConditionalOnClass`, `@ConditionalOnMissingBean`, `@ConditionalOnProperty`.
- Ta propre config gagne grâce à `@ConditionalOnMissingBean` (ex. ton `SecurityFilterChain` remplace celui par défaut).
- `@SpringBootApplication` = `@Configuration` + `@EnableAutoConfiguration` + `@ComponentScan` (scan depuis le package de la classe principale, vers le bas).
- Diagnostic : `--debug` (rapport des conditions). Starter = lot de dépendances cohérentes.

## 3. Proxys, `@Transactional`
- Spring enveloppe le bean dans un **proxy** : il ouvre la transaction, appelle la méthode, fait `commit` ou `rollback`.
- Rollback par défaut sur `RuntimeException` et `Error`, **pas** sur les exceptions vérifiées (`rollbackFor` pour changer). Un `try/catch` qui avale l'exception empêche le rollback.
- **Appel interne (`this.methode()`) = le proxy est contourné = annotation ignorée.** Solution : extraire dans un autre bean (ou `TransactionTemplate`). Méthode `private` : ignorée aussi.
- `readOnly = true` est une **indication** (flush désactivé, connexion en lecture seule), pas une garantie.
- Même mécanisme pour `@PreAuthorize`, `@Async`, scopes.

## 4. JPA / Hibernate
- **N+1** : 1 requête pour la liste, puis 1 par élément pour chaque relation `LAZY`. Se **cascade** sur chaque niveau de relation.
- Solutions : `JOIN FETCH`, `@EntityGraph` (plan de chargement par requête, mapping reste `LAZY`), `@BatchSize`, projection DTO. **Pas** `EAGER` (n'est pas une solution).
- Fetch join sur **collection** : lignes multipliées, `MultipleBagFetchException` avec des `List` (utiliser `Set`), et avec la **pagination** Hibernate pagine **en mémoire** (`HHH90003004`). Remède : `@BatchSize` ou requête en 2 temps (page d'ids, puis chargement).
- `LazyInitializationException` : accès à une relation lazy non chargée **hors transaction**. `open-in-view=false` (OSIV désactivé) la rend visible au lieu de la masquer ; OSIV garde la **connexion** du pool occupée et cache des N+1. Il n'affecte **pas** le rollback.
- Mapper en **DTO dans le service** (frontière transactionnelle), jamais d'entités dans le contrôleur.

## 5. Spring Data
- Requête **dérivée** déduite du nom de la méthode, **validée au démarrage** (propriété inconnue = échec). Paramètres liés par **position**.
- Dérivée pour les cas simples ; `@Query` JPQL pour jointures/agrégats ; `@Query(nativeQuery = true)` pour le SQL spécifique (PostGIS), non validé au démarrage ; `@Modifying` pour les écritures.
- Pas « plus optimisée » : juste plus concise et vérifiée tôt.
- **Pagination** : paramètre `Pageable` (`?page=0&size=20&sort=code,asc`, page 0-based). `Page` = données + **`COUNT`** (total). `Slice` = pas de `COUNT`, seulement `hasNext()`. `JpaRepository` étend déjà `PagingAndSortingRepository`.

## 6. REST et validation
- `@PathVariable` : **identifier** une ressource. `@RequestParam` : filtrer/trier/paginer (obligatoire par défaut). `@RequestBody` : corps JSON (Jackson).
- Validation : `spring-boot-starter-validation`, contraintes sur les champs **obligatoires** (`@NotBlank`, `@NotNull`, `@Size`, `@Min`…), **`@Valid`** devant `@RequestBody`.
- `@RestControllerAdvice` + `ProblemDetail` (RFC 9457) pour des erreurs centralisées. `MethodArgumentNotValidException` (corps invalide) ≠ `HttpMessageNotReadableException` (JSON illisible) ≠ `HandlerMethodValidationException` (paramètres).
- **Statuts** : 200 OK, **201 Created + `Location`**, **204** (suppression), 400 invalide, **401** non authentifié, **403** pas le droit, 404 introuvable, **409 conflit**.
- **Idempotent** = répéter la requête laisse le serveur dans le même état. `GET`, `PUT`, `DELETE` oui ; `POST` non ; `PATCH` pas garanti. `PUT` remplace tout, `PATCH` modifie partiellement.

## 7. Sécurité
- Par défaut : tout est protégé, un utilisateur `user`, mot de passe généré dans les logs, formulaire + Basic, CSRF actif.
- **Authentification** (qui ?) → échec **401**. **Autorisation** (quels droits ?) → échec **403**. Un JWT expiré = pas authentifié = 401.
- `SecurityFilterChain` : **première règle qui correspond gagne** (l'ordre compte). `hasRole("ADMIN")` cherche `ROLE_ADMIN`. `@PreAuthorize` avec `@EnableMethodSecurity`.
- API JWT : **stateless**, CSRF désactivé, filtre qui lit `Authorization: Bearer`, `PasswordEncoder` (BCrypt, jamais en clair).
- `401` produit par l'`AuthenticationEntryPoint`, `403` par l'`AccessDeniedHandler`.

## 8. Tests
- **Unitaire** : `@ExtendWith(MockitoExtension.class)` + `@Mock` + `@InjectMocks`, **sans Spring**. Vérifier d'abord le **résultat** (`assert`), `verify` seulement si l'appel est l'effet attendu.
- **Tranches** : `@WebMvcTest` (couche web + `MockMvc` + `@MockitoBean`), `@DataJpaTest` (JPA + H2).
- **`@SpringBootTest`** : intégration complète, lent, à garder pour les scénarios clés. Pyramide : beaucoup d'unitaires, quelques tranches, peu d'intégration.
- `@Mock` : Mockito possède le mock. `@MockitoBean` : le mock est **enregistré dans le contexte Spring** (remplace `@MockBean`, supprimé dans Boot 4). `@Autowired` n'est jamais un mock.

## 9. Configuration, Actuator
- `${VAR:defaut}` : placeholder avec valeur par défaut, résolu dans tout l'`Environment`.
- Priorité : **ligne de commande > propriétés système (`-D`) > variables d'environnement > `application-{profil}.properties` > `application.properties`**.
- Profil : `application-prod.properties`, activé par `spring.profiles.active=prod` (`SPRING_PROFILES_ACTIVE`). `@Profile` sur un bean.
- `@ConfigurationProperties` : groupement, typage (`Duration`), *relaxed binding*, validation (`@Validated`), immutabilité (`record`). Une valeur absente donne `null` sauf validation.
- **Actuator** : seul **`health`** exposé par défaut en HTTP ; autres via `management.endpoints.web.exposure.include`. Risques : `env` (config), `heapdump` (mémoire, secrets), `loggers`, `shutdown`. Protéger : exposer le minimum, masquer les valeurs (`show-values=NEVER`), authentifier (`hasRole("ADMIN")` ; `EndpointRequest`), idéalement port de gestion séparé. Métriques : Micrometer.

## 10. Phrases prêtes à l'emploi
- « Spring enveloppe le bean dans un **proxy** ; un appel interne contourne le proxy, donc l'annotation est ignorée. »
- « Je garde `LAZY` partout, je charge ce qu'il faut avec un `@EntityGraph`, et je mappe en DTO dans le service. »
- « Boot applique des auto-configurations **conditionnelles** ; mes propres beans gagnent grâce à `@ConditionalOnMissingBean`. »
- « 401 : je ne sais pas qui tu es. 403 : je sais qui tu es, mais tu n'as pas le droit. »
- « Je teste la logique en unitaire avec Mockito, la couche web avec `@WebMvcTest`, et j'utilise peu de `@SpringBootTest`. »
