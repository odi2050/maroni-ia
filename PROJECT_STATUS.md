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

## État actuel — développement sans compilation

- Référence amont compilée avec succès (run 46952491402). Premier build Maroni (46963384141) en échec sur références Firebase ; corrections enregistrées mais non compilées.
- Identité Maroni IA, applicationId indépendant, logo pirogue, slogan et page À propos ; français partiel, autres langues conservées.
- Fournisseurs Mistral, Albert, Ollama et vLLM ajoutés ; compatibilité non testée.
- Firebase retiré, appels sponsors neutralisés, rafraîchissement models.dev automatique désactivé, endpoint RikkaHubAPI vide neutralisé. Audit réseau non exhaustif.
- HTTP et HTTPS autorisés ; avertissements OpenAI compatible et MCP ; redirections inter-protocoles désactivées dans les moteurs configurés.
- Chiffrement des champs sensibles DataStore via Keystore, marqueur explicite de version ; non testé. Conversations non chiffrées par ce mécanisme.
- Sauvegardes : primitive et tests écrits, intégration et streaming non réalisés. Les exports actuels restent non chiffrés.
- Workflow vérifié en déclenchement manuel uniquement. Ne lancer ni compilation ni tests avant autorisation explicite du propriétaire.
- Restent notamment : sauvegardes, audit MCP et OAuth, traductions, mise à jour indépendante, audit des dépendances et validation sur appareil.


## Point de reprise alpha — état le plus récent

Cette section remplace les constats devenus obsolètes ci-dessus.

- Sauvegardes : chiffrement streaming Tink v2 intégré aux parcours local, WebDAV et S3 ; import historique ZIP avec avertissement ; limites d'extraction et nettoyage du répertoire temporaire ajoutés. Tests écrits, non exécutés. Vérifier les chemins d'export sans mot de passe, les limites de téléchargement et la restauration après erreur.
- MCP Apps : négociation de capacité, lecture des ressources ui://, WebView isolée, pont JSON-RPC, confirmations, visibilité des outils, cache privé et affichage dans les conversations implémentés. Plein écran recrée la WebView. Isolation explicite par conversation et conformité réelle restent à valider.
- Priorité alpha : arrêter les extensions de périmètre, corriger les incohérences statiques, préparer la signature et documenter les tests sur appareil.
- Aucun APK Maroni validé. Ne pas présenter les fonctionnalités implémentées comme testées.
- Compilation, tests Gradle et publication suspendus jusqu'au feu vert explicite du propriétaire. HTTP et HTTPS restent autorisés.
