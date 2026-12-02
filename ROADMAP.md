# Feuille de route

1. **Référence.** Conserver la base RikkaHub sur `master` et les sources de Maroni IA sur `develop`.
2. **Alpha Android.** Vérifier les changements Kotlin et ressources, exécuter les tests JVM, produire l'APK universel et vérifier sa signature.
3. **Validation fonctionnelle.** Installer l'alpha sur Android, contrôler les fournisseurs, HTTP et HTTPS, MCP Apps, OAuth, sauvegarde et restauration. Consigner les résultats dans `MARONI_VALIDATION.md`.
4. **Préversion signée.** Utiliser la clé permanente protégée, associer la release au commit validé et publier les sommes SHA-256.
5. **Avant la version stable.** Actualiser les dépendances signalées par l'audit, établir la provenance des binaires embarqués, vérifier les permissions et mesurer les communications sortantes sur appareil.
