# État de Maroni IA — 3 décembre 2026

Branche de travail `develop`. Base RikkaHub 3.3.4 `4a05c408` sur `master`. Dernier point de reprise avant le durcissement de l'alpha `99cbe81c` (172 commits depuis la base).

| Sujet | État observé |
|---|---|
| Référence amont | Le suivi précédent cite le run 46952491402 comme compilation debug et tests JVM réussis. Il cite le run 46963384141 comme premier build Maroni en échec avant retrait complet de Firebase. |
| Identité et fournisseurs | Version 0.1.0-alpha.1, applicationId release `io.github.odi2050.maroniia`, logo pirogue, français partiel, OpenAI, Mistral, Albert, Ollama et vLLM présents dans les sources. Vérification des fournisseurs réels en attente. |
| Confidentialité | Keystore/AES-GCM pour les champs sensibles DataStore, sauvegarde Android désactivée, appels Firebase retirés du code et du catalogue. Le profil de démarrage généré de l'amont contient encore des références historiques. L'historique Room et les fichiers locaux restent protégés par le sandbox Android. |
| MCP Apps | Les résultats privés nécessitent le même identifiant de conversation, d'assistant, de message, d'invocation, de serveur et d'outil, ainsi que la même connexion SDK. Les résultats restent en mémoire avec expiration et éviction. Une copie, un résultat expiré ou une reconnexion conserve le rendu texte. Les actions de la vue exigent une confirmation. |
| Sauvegardes | Exports local, secours, WebDAV et S3 chiffrés. Import ZIP hérité sur choix explicite. Les téléchargements de restauration, les archives déchiffrées et l'extraction ont des plafonds distincts. |
| Transport | HTTP reste utilisable et HTTPS recommandé. Les certificats système et utilisateur sont acceptés par la configuration réseau Android. Les redirections automatiques MCP/OAuth sont désactivées. |
| Conformité et dépendances | Signatures du SDK MCP contrôlées dans le tag `0.15.0-rikka.4`, protocole MCP Apps ciblé `2026-01-26`. Validation WebView/appareil, transitives Gradle, avis frontend et provenance des binaires natifs à poursuivre avant diffusion stable. |
| Livraison | CI manuelle, vérification de signature et d'empreinte, archive universelle et préversion GitHub documentées dans `MARONI_VALIDATION.md`. |

Le diff et le journal Git associent les changements à leurs commits. Des cas JVM couvrent le propriétaire du résultat MCP, la connexion, la taille et l'expiration. Les tests Android et fournisseurs réels restent à réaliser, avec contrôles détaillés dans `MARONI_VALIDATION.md`.

Le commit `ab56605a` introduit l'isolation MCP, le durcissement des sauvegardes et la CI de livraison. Le commit suivant uniformise le nom du lanceur dans toutes les langues et ajoute les avertissements HTTP aux formulaires WebDAV et S3.
