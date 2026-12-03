# Maroni IA

**Votre IA. Vos données. Votre liberté.**

Maroni IA est une application Android de conversation qui permet de choisir ses fournisseurs IA et ses serveurs MCP. Elle dérive de [RikkaHub](https://github.com/rikkahub/rikkahub), dont elle conserve l'attribution et la [licence AGPL-3.0](LICENSE).

## Installation

Les APK publiés pour Maroni IA sont disponibles sur [GitHub Releases](https://github.com/odi2050/maroni-ia/releases). La validation de l'alpha, la vérification SHA-256, l'installation et les mises à jour sont documentées dans [MARONI_VALIDATION.md](MARONI_VALIDATION.md).

## Développement

La branche `develop` contient Maroni IA et `master` conserve la référence amont. Le build Android utilise JDK 21, les SDK Android 36.1, 37.0 et 37.2, Node.js 24 et pnpm 11. Le workflow manuel installe les dépendances épinglées et exécute les tests JVM. Les [instructions du projet](MARONI_INSTRUCTIONS.md), l'[état des travaux](PROJECT_STATUS.md) et le [format de sauvegarde](MARONI_BACKUP_FORMAT.md) sont tenus sur `develop`.

## Fonctionnalités héritées de RikkaHub

- 🎨 Material 3 Expressive design
- 📦 Workspace: a proot-based Linux agent environment
- 📱 Phone Use: let the AI operate your phone
- 🎬 Media generation (image and video)
- 🔄 Multiple AI Provider Support: custom API / URL / models (all OpenAI, Google, Anthropic compatible api)
- 🖥️ Web access for multi-platform use
- 🛠️ MCP and Skills support
- 📝 Markdown Rendering (with code highlighting, Latex formulas, tables, Mermaid)
- 🔍 Search capabilities (Exa, Tavily, Zhipu, LinkUp, Brave, Perplexity, etc.)
- 🧩 Prompt variables (model name, time, etc.)
- 🤳 QR code export and import for providers
- 🤖 Agent customization
- 🧠 File-based memory
- 📝 AI Translation
- 🌐 Custom HTTP request headers and request bodies
- 💌 Silly Tavern character card import

## Langue et résultats MCP

Dans **Réglages → Général → Langue de l’application**, choisissez le français, une autre langue disponible ou la langue de l’appareil.

Lorsqu’un outil MCP déclare une interface, son résultat interactif s’affiche sous l’appel dans la conversation. Vous pouvez le réduire, l’ouvrir en plein écran ou y revenir avec un lien `ui://` de la réponse. Les actions de l’interface qui appellent un autre outil ou ouvrent un lien web demandent une autorisation. Après un redémarrage ou l’expiration d’un résultat interactif, relancez l’outil pour rouvrir l’interface. Le résultat textuel enregistré reste accessible dans l’historique.

## Documentation technique

This project is developed using [Android Studio](https://developer.android.com/studio).

Technology stack documentation:

- [Kotlin](https://kotlinlang.org/) (Development language)
- [Koin](https://insert-koin.io/) (Dependency Injection)
- [Jetpack Compose](https://developer.android.com/jetpack/compose) (UI framework)
- [DataStore](https://developer.android.com/topic/libraries/architecture/datastore) (Preference data
  storage)
- [Room](https://developer.android.com/training/data-storage/room) (Database)
- [Coil](https://coil-kt.github.io/coil/) (Image loading)
- [Material 3 Expressive](https://m3.material.io/) (UI design)
- [Navigation 3](https://developer.android.com/guide/navigation/navigation-3) (Navigation)
- [Okhttp](https://square.github.io/okhttp/) (HTTP client)
- [kotlinx.serialization](https://github.com/Kotlin/kotlinx.serialization) (JSON serialization)

## Attribution

RikkaHub et ses contributeurs sont à l'origine de l'application. Les traductions historiques du README sont disponibles en [chinois simplifié](README_ZH_CN.md) et en [chinois traditionnel](README_ZH_TW.md). Elles décrivent le projet d'origine.
