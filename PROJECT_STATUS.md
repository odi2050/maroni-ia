# État du projet — 2026-12-02

- Dépôt public odi2050/maroni-ia créé par le propriétaire ; accès écriture vérifié.
- Branche develop créée depuis master.
- Configuration Gradle inspectée : version amont 3.3.4, SDK 37.2, Java 17, minSdk 26, variantes github/play, Firebase présent.
- Aucun changement applicatif ni build indépendant validé à ce stade.
- Prochaine étape : examiner les workflows amont, vérifier la référence exacte et lancer une compilation debug indépendante sans secrets de production.

## Reprise de développement

- Instructions originales retrouvées dans la bibliothèque du projet et audit initial relu.
- Workflows de publication amont neutralisés sur develop uniquement ; master inchangé. Ne pas activer les workflows amont sur master.
- Workflow maroni-reference.yml créé : JDK 21, Node 22, pnpm 11, SDK explicites, configuration Google fictive, build debug, tests JVM, artifact 14 jours. Aucun secret réel. Actions référencées par tags, à épingler avant livraison.
- Aucun run observé pour le commit 65a233e0506b60f414135f7c0114f50fed39cc0e lors de la vérification. Vérifier activation Actions et permissions du fork.
- Aucun APK ni test validé. La référence conserve Firebase et ne doit pas être installée comme Maroni IA.
- Après référence : retirer Firebase, désactiver serveur web et trafic amont par défaut, protéger secrets et exports, imposer approbation MCP, examiner TLS/permissions, dépendances et identité. Pas de release sans validation explicite.

## Référence validée — 2026-12-02

Run 46952491402, commit 33f00e7 : succès de la compilation GithubDebug, tâche de tests JVM et upload APK de référence. Les tests sur appareil et la sécurité applicative restent non validés. Prochaine étape : modifications ciblées de confidentialité et identité, avec CI après chaque lot. Ne pas distribuer l'APK de référence comme Maroni IA.
