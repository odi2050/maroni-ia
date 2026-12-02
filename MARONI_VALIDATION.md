# Validation de Maroni IA 0.1.0-alpha.1

## Contrôles sur appareil

- [ ] Installer l'APK et vérifier le nom, l'icône, le français et les autres langues.
- [ ] Configurer OpenAI, Mistral, Albert et un endpoint auto-hébergé. Contrôler la liste des modèles, le streaming, les outils et les pièces jointes.
- [ ] Vérifier HTTP avec avertissement, HTTPS public, HTTPS avec CA privée Android et rejet d'un certificat invalide.
- [ ] Vérifier le chargement de la ressource MCP Apps, la notification des arguments puis du résultat, le plein écran, la confirmation et la révocation de la configuration. Dupliquer la conversation et vérifier le rendu texte sans remontage de la vue privée.
- [ ] Tester OAuth avec PKCE et callback local, puis renouvellement et révocation du jeton.
- [ ] Vérifier le stockage des secrets après redémarrage, la réaction à un fichier altéré et l'absence de secrets dans les journaux.
- [ ] Vérifier les sauvegardes local, WebDAV et S3, l'import ZIP hérité, l'annulation, la restauration sur un autre appareil et l'intégrité de la base.
- [ ] Observer les destinations réseau, notamment au premier démarrage et pendant une session sans fournisseur configuré.

## Compilation et publication

Le workflow **Maroni IA Alpha** est manuel et exécute les tests JVM avant de fournir l'APK universel. GitHub doit connaître le workflow sur sa branche par défaut. `master` reste la référence amont. Pour exécuter ce workflow, utiliser `develop` comme branche par défaut de GitHub, sans modifier l'historique de `master`.

- **Compilation de test** avec l'option `publish` décochée. Artifact `maroni-alpha-debug` avec APK et `SHA256SUMS`, conservé 30 jours. L'application de test utilise le suffixe `.debug`.
- **Préversion permanente** avec `publish` coché. Le job de signature utilise l'environnement GitHub `maroni-release` restreint à `develop`. Configurer `MARONI_KEYSTORE_B64`, `MARONI_STORE_PASSWORD`, `MARONI_KEY_ALIAS` et `MARONI_KEY_PASSWORD` comme secrets d'environnement. Configurer `MARONI_CERT_SHA256` avec les 64 chiffres hexadécimaux de l'empreinte SHA-256 du certificat, sans séparateurs. Conserver une copie chiffrée hors GitHub de la clé permanente.
- Le job de signature vérifie le certificat et l'identité Android. Le job de publication rattache `v0.1.0-alpha.1` au commit testé et joint l'APK signé avec `SHA256SUMS`. Les sources correspondantes sont accessibles depuis le tag sous AGPL-3.0.

## Installation et mise à jour

Télécharger l'APK et `SHA256SUMS` sur la page Releases. Vérifier l'archive avec `sha256sum --check SHA256SUMS` ou calculer son empreinte sur Windows avec `Get-FileHash -Algorithm SHA256 <APK>`. Ouvrir ensuite l'APK sur Android et autoriser son installation depuis l'application utilisée pour l'ouvrir. Ce paquet requiert Android 8 ou plus et cible les architectures ARM64 et x86-64.

Pour chaque mise à jour, conserver l'applicationId et la même clé de publication, augmenter le `versionCode` et comparer l'empreinte du certificat. Les installations debug et release sont distinctes. Toute migration de données se fait par sauvegarde chiffrée et restauration. RikkaHub reste attribué comme projet d'origine.

## Résultats locaux de l’alpha debug

L’assembleur a produit un APK universel avec une signature de développement v2 vérifiée. Le paquet `io.github.odi2050.maroniia.debug`, la version, les architectures ARM64 et x86-64, et l’alignement ont été contrôlés. Les tests JVM du commit `efd37666` ont donné 567 réussites, zéro échec et un cas ignoré qui dépend d’une archive réelle DeepSeek. Les cases ci-dessus correspondent aux vérifications Android et aux services réels encore en attente.
