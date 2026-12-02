# Maroni IA — Instructions de développement

Conserver AGENTS.md amont et appliquer ces instructions complémentaires. Application Android Kotlin/Compose, nom public Maroni IA, licence AGPL-3.0 et attribution RikkaHub. Travailler sur develop et préserver master comme référence initiale.

Priorités : compilation indépendante, sécurité des clés API et sauvegardes, télémétrie facultative, validation TLS, approbation MCP, permissions minimales, identité et français, fournisseurs OpenAI/Mistral/Albert et auto-hébergés. Ne jamais publier de secrets. Tester et documenter les changements, maintenir PROJECT_STATUS.md et ROADMAP.md. Ne pas diffuser un APK comme sécurisé avant validation.

Ce document est une synthèse provisoire des décisions disponibles et non une transcription exhaustive de la mission initiale.

## Transport HTTP / HTTPS — décision utilisateur
Les deux protocoles doivent rester disponibles pour les fournisseurs IA, MCP et services auto-hébergés. HTTPS recommandé par défaut ; HTTP autorisé sur choix explicite via URL ou sélecteur. Prévoir un avertissement non bloquant sur les risques de transmission en clair. Ne pas imposer de blocage global HTTP. Conserver la validation TLS et la compatibilité CA privées.


## Compilation — règle impérative du propriétaire
Regrouper toutes les modifications avant compilation. Ne déclencher aucun build, test Gradle ou publication APK sans autorisation explicite du propriétaire. Le workflow alpha doit rester exclusivement manuel. Les commits et revues statiques restent autorisés.
