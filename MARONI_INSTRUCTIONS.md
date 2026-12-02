# Maroni IA — Instructions de développement

Conserver AGENTS.md amont et appliquer ces instructions complémentaires. Application Android Kotlin/Compose, nom public Maroni IA, licence AGPL-3.0 et attribution RikkaHub. Travailler sur develop et préserver master comme référence initiale.

Priorités : compilation indépendante, sécurité des clés API et sauvegardes, télémétrie facultative, validation TLS, approbation MCP, permissions minimales, identité et français, fournisseurs OpenAI/Mistral/Albert et auto-hébergés. Ne jamais publier de secrets. Tester et documenter les changements, maintenir PROJECT_STATUS.md et ROADMAP.md. Ne pas diffuser un APK comme sécurisé avant validation.

Ce document est une synthèse provisoire des décisions disponibles et non une transcription exhaustive de la mission initiale.

## Transport HTTP / HTTPS — décision utilisateur
Les deux protocoles doivent rester disponibles pour les fournisseurs IA, MCP et services auto-hébergés. HTTPS recommandé par défaut ; HTTP autorisé sur choix explicite via URL ou sélecteur. Prévoir un avertissement non bloquant sur les risques de transmission en clair. Ne pas imposer de blocage global HTTP. Conserver la validation TLS et la compatibilité CA privées.


## Compilation — règle impérative du propriétaire
Regrouper toutes les modifications avant compilation. Ne déclencher aucun build, test Gradle ou publication APK sans autorisation explicite du propriétaire. Le workflow alpha doit rester exclusivement manuel. Les commits et revues statiques restent autorisés.

## MCP Apps — exigence utilisateur
Supporter les interfaces interactives MCP Apps dans les conversations Android, indépendamment du fournisseur LLM, selon SEP-1865 (2026-01-26), extension io.modelcontextprotocol/ui. Affichage inline puis plein écran. Conserver le fallback texte. Ne jamais annoncer la capacité avant implémentation effective. Isoler HTML dans iframe sandboxée dans WebView dédiée, CSP restrictive, aucune interface JavaScript native exposée au contenu non fiable, accès fichiers/cookies/capteurs refusés par défaut. Valider source des messages, JSON-RPC, serveur et visibilité des outils ; confirmation utilisateur pour actions sensibles. Ne pas transmettre secrets ni historique complet à la vue. HTTP et HTTPS restent disponibles pour MCP. Aucun build avant autorisation.


## Autonomie de développement — instruction permanente du propriétaire

Le propriétaire délègue les décisions techniques et autorise la poursuite autonome du développement, des corrections, de la sécurité, de la documentation et des commits sur develop, sans validation systématique ni demande de continuer entre les étapes. Regrouper les travaux et avancer autant que possible dans chaque session. Ne solliciter le propriétaire que pour un blocage réel, une décision hors périmètre, une action irréversible ou une autorisation imposée par la plateforme. Documenter les décisions, limites et résultats vérifiés. Conserver HTTP et HTTPS. La consigne antérieure de ne lancer aucune compilation, aucun test Gradle ni publication APK sans feu vert explicite reste applicable. Cette délégation de développement ne supprime pas les confirmations de sécurité destinées aux utilisateurs de l'application.
