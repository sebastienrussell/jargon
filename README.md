# Jargon

Localisation Kotlin Multiplatform (Android, iOS, JVM) à partir d'un **Translation file** JSON unique, où toutes les Locales d'une même Key sont côte à côte.

Un plugin Gradle valide le fichier au build et génère des **Accessors** typés qui embarquent les Translations dans le code Kotlin. Une Key inexistante ne compile pas, un Placeholder oublié non plus. La librairie ne dépend pas de Compose : elle s'utilise aussi bien dans une couche domaine, un ViewModel ou du Kotlin pur.

```json
{
  "welcomeText": { "en": "Welcome to my app", "fr": "Bienvenue sur mon application" },
  "greeting":    { "en": "Hello {name}",      "fr": "Bonjour {name}" }
}
```

```kotlin
Jargon.welcomeText               // "Bienvenue sur mon application" pour un utilisateur francophone
Jargon.greeting(name = "Seb")    // "Bonjour Seb"
```

Le vocabulaire (Key, Translation, Locale, Fallback chain…) est défini dans [`GLOSSARY.md`](GLOSSARY.md), et les décisions de conception dans [`docs/adr/`](docs/adr/).

## Installation

Jargon est publié sur GitHub Packages, qui demande un jeton GitHub même pour télécharger un paquet public.

1. Créez un [jeton d'accès personnel **classic**](https://github.com/settings/tokens) avec la seule permission `read:packages`.
2. Ajoutez-le à `~/.gradle/gradle.properties`, donc hors du projet, pour ne jamais le commiter :

   ```properties
   jargonUsername=votre-identifiant-github
   jargonPassword=votre-jeton
   ```

3. Déclarez le dépôt dans le `settings.gradle.kts` du projet consommateur, pour le plugin et pour le runtime :

   ```kotlin
   pluginManagement {
       repositories {
           google()
           mavenCentral()
           gradlePluginPortal()
           maven("https://maven.pkg.github.com/sebastienrussell/jargon") {
               name = "jargon"
               credentials(PasswordCredentials::class)
               content { includeGroupAndSubgroups("io.github.sebastienrussell") }
           }
       }
   }

   dependencyResolutionManagement {
       repositories {
           google()
           mavenCentral()
           maven("https://maven.pkg.github.com/sebastienrussell/jargon") {
               name = "jargon"
               credentials(PasswordCredentials::class)
               content { includeGroupAndSubgroups("io.github.sebastienrussell") }
           }
       }
   }
   ```

En CI, passez le jeton par les variables d'environnement `ORG_GRADLE_PROJECT_jargonUsername` et `ORG_GRADLE_PROJECT_jargonPassword`.

Appliquez ensuite le plugin à votre module Kotlin Multiplatform :

```kotlin
plugins {
    kotlin("multiplatform")
    id("io.github.sebastienrussell.jargon") version "0.1.0"
}

jargon {
    packageName = "com.example.app"
    defaultLocale = "en"
}
```

Le plugin ajoute lui-même la dépendance `io.github.sebastienrussell:jargon-runtime`, dans la même version que lui, au source set `commonMain`. Le code généré est branché sur `commonMain`, et il est aussi généré à chaque synchronisation Gradle de l'IDE, ce qui active l'autocomplétion sans build préalable.

Le runtime cible Android (`minSdk` 21), `iosArm64`, `iosSimulatorArm64` et `jvm`.

Le plugin demande un JDK 17 ou plus récent, et il est testé avec Gradle 9.

## Le Translation file

Par défaut, le Translation file est `src/commonMain/translations.json`. C'est un objet JSON qui associe chaque **Key** à ses **Translations** par **Locale**.

### Keys

Une Key est en lowerCamelCase strict : chaque segment respecte `[a-z][a-zA-Z0-9]*` et ne peut pas être un mot-clé Kotlin (`class`, `in`, `object`…). La Key devient telle quelle le nom de son Accessor, sans aucune conversion ([ADR-0003](docs/adr/0003-strict-lowercamelcase-keys.md)). `welcome_text`, `Welcome` ou `1st` sont refusées.

### Groups

Un `.` dans une Key la range dans un **Group**, qui devient un objet imbriqué. Les Groups s'imbriquent sur autant de niveaux que nécessaire :

```json
{
  "onboarding.welcomeTitle": { "en": "Welcome" },
  "settings.account.title":  { "en": "Account" }
}
```

```kotlin
Jargon.onboarding.welcomeTitle
Jargon.settings.account.title
```

Seuls les `.` comptent : une imbrication JSON n'est jamais un Group. Un même nom ne peut pas être à la fois une Key et un Group (`onboarding` et `onboarding.title`).

### Locales

Une Locale est un tag BCP 47 composé d'une langue et d'une région optionnelle : `en`, `fr`, `fr-CA`, `es-419`. La casse est normalisée (`fr-ca` équivaut à `fr-CA`).

Les **Supported locales** sont toutes les Locales qui apparaissent dans le fichier. La **Default locale**, déclarée dans le DSL, doit en faire partie : chaque Key doit avoir une Translation pour elle.

### Placeholders

Un **Placeholder** s'écrit `{nom}`, avec un nom en lowerCamelCase. Une Key qui contient des Placeholders devient une fonction à paramètres `String` nommés :

```json
{ "fullName": { "en": "{first} {last}", "fr": "{last}, {first}" } }
```

```kotlin
Jargon.fullName(first = "Ada", last = "Lovelace")
```

- Les paramètres suivent l'ordre de première apparition dans la Translation de la Default locale.
- Chaque Locale peut placer les Placeholders dans l'ordre qu'exige sa grammaire.
- Un même Placeholder peut apparaître plusieurs fois.
- Toutes les Translations d'une Key doivent utiliser les mêmes Placeholders.
- Le nom `locale` est réservé au paramètre de Locale explicite.
- Les valeurs sont insérées telles quelles : une accolade contenue dans une valeur n'est jamais interprétée.

### Accolades littérales

Pour afficher une accolade, doublez-la : `{{` affiche `{` et `}}` affiche `}`. Toute autre accolade isolée est une erreur. Cet échappement est indépendant de celui du JSON.

```json
{ "codeHint": { "en": "Write {{name}} to insert {name}" } }
```

## Options du DSL

| Option | Défaut | Rôle |
|---|---|---|
| `packageName` | aucun, **obligatoire** | Package du code généré |
| `defaultLocale` | aucun, **obligatoire** | Default locale, en tag BCP 47 |
| `objectName` | `"Jargon"` | Nom de l'objet généré, en PascalCase |
| `translationFile` | `src/commonMain/translations.json` | Emplacement du Translation file |
| `visibility` | `"public"` | Visibilité du code généré : `"public"` ou `"internal"` |
| `strict` | `false` | Une Translation manquante devient une erreur |

```kotlin
jargon {
    packageName = "com.example.app"
    defaultLocale = "en"
    objectName = "Strings"
    translationFile = file("i18n/strings.json")
    visibility = "internal"
    strict = true
}
```

## Accessors générés

- Une Key sans Placeholder donne une propriété : `Jargon.welcomeText`.
- Une Key avec Placeholders donne une fonction : `Jargon.greeting(name = "Seb")`.
- Chaque Accessor accepte une Locale explicite, qui remplace l'Effective locale pour cet appel : `Jargon.welcomeText(Jargon.Locales.FR)` ou `Jargon.greeting(name = "Seb", locale = Jargon.Locales.FR)`.
- `Jargon.Locales` contient une constante `LocaleTag` par Supported locale : `EN`, `FR`, `FR_CA`, `ES_419`.

Les Translations sont embarquées dans le code généré, et le Translation file n'est jamais lu à l'exécution ([ADR-0002](docs/adr/0002-translations-embedded-in-generated-code.md)).

## Validation au build

La tâche `generateJargon` valide tout le fichier et la configuration avant de générer quoi que ce soit. Elle rapporte toutes les erreurs d'un coup, et chaque message nomme la Key, la Locale et la règle en cause :

```text
Jargon found 2 error(s) in src/commonMain/translations.json:
  - Key 'greeting': every Translation of a Key must use the same Placeholders, but Locale 'en' uses {name} and Locale 'fr' uses {nom}
  - Key 'save', Locale 'en': missing Translation for the Default locale; every Key needs one
```

Le build échoue dans les cas suivants :

- Translation manquante pour la Default locale ;
- Placeholders différents d'une Locale à l'autre ;
- Key qui n'est pas en lowerCamelCase, ou dont un segment est un mot-clé Kotlin ;
- nom à la fois Key et Group ;
- Key déclarée deux fois ;
- tag de Locale invalide (`francais`, `fr_CA`), ou même Locale écrite deux fois dans une Key, y compris à la casse près (`fr-CA` et `fr-ca`) ;
- accolade isolée, ou nom de Placeholder invalide ;
- Translation file absent, JSON invalide, ou fichier qui ne suit pas la forme Key → Locale → Translation ;
- `packageName` ou `defaultLocale` absent ou invalide, `objectName` invalide, `visibility` non prise en charge.

Une Translation manquante pour une Supported locale autre que la Default locale produit un **avertissement** : le Fallback chain s'applique. Avec `strict = true`, elle devient une **erreur**, ce qui est utile en CI avant une release.

Les avertissements restent visibles à chaque build : en entier quand ils changent, puis en une ligne qui renvoie au rapport `build/jargon/jargon-warnings.txt` tant que le Translation file ne change pas.

La tâche est incrémentale : elle ne se relance que si le Translation file ou une option du DSL change. Elle est compatible avec le configuration cache.

## Résolution des Locales

### Effective locale

Sans Locale explicite, chaque Accessor résout depuis l'**Effective locale**, recalculée à chaque accès :

1. la **Forced locale** `JargonLocale.forced`, si elle existe ;
2. sinon, la première Locale des préférences système qui correspond à une Supported locale, d'abord exactement, puis par sa langue seule ;
3. sinon, la Default locale.

Avec les préférences système `[de, fr-CA]` et les Supported locales `en` (Default) et `fr`, l'Effective locale est `fr`.

Les préférences système viennent de la `LocaleList` par défaut sur Android, de `NSLocale.preferredLanguages` sur iOS et de `Locale.getDefault()` sur JVM. Comme l'Effective locale est recalculée à chaque accès, la langue par application d'Android 13+ est prise en compte sans code supplémentaire.

### Fallback chain

Pour chaque Key, à partir de l'Effective locale ou de la Locale explicite, le **Fallback chain** essaie la région, puis la langue seule, puis la Default locale : `fr-CA` → `fr` → Default locale. Une Locale qui n'est pas prise en charge (`de`) aboutit donc à la Default locale, sans jamais lever d'exception.

### Forced locale

```kotlin
JargonLocale.forced = Jargon.Locales.FR  // toute l'app passe en français
JargonLocale.forced = null               // retour aux préférences système
```

`JargonLocale.forced` est global et n'est pas observable : dans une UI réactive, relisez les Accessors après l'avoir changé (par exemple en le stockant aussi dans l'état de l'écran).

### Locale explicite

```kotlin
Jargon.welcomeText(Jargon.Locales.FR_CA)
Jargon.greeting(name = "Seb", locale = LocaleTag.parse("fr"))
```

`LocaleTag.parse` lève une `IllegalArgumentException` sur un tag invalide, et `LocaleTag.parseOrNull` retourne `null`.

### API publique

L'app n'utilise que les Accessors générés, `LocaleTag` et `JargonLocale`. Les autres types publics du runtime sont réservés au code généré : ils portent l'annotation `@JargonGeneratedApi`, et les appeler directement ne compile pas.

En v1, l'app ne peut pas lire l'Effective locale, par exemple pour formater dates et nombres dans la même Locale que ses textes. Le formatage selon la Locale est hors périmètre, et cette lecture pourra être ajoutée sans rien casser.

## Showcase

Le [Showcase](showcase/) est une app Android (Jetpack Compose) qui démontre chaque comportement : Accessor simple, Placeholder relié à un champ texte, sélecteur de Locale (Système, `en`, `fr`, `fr-CA`), Fallback chain et Accessor groupé. Son Translation file vit dans le module KMP partagé [`showcase/shared`](showcase/shared/src/commonMain/translations.json), qui applique le plugin via un build inclus, exactement comme un projet externe.

```shell
./gradlew :showcase:androidApp:installDebug
```

## Développement

- `./gradlew build` construit le runtime, le plugin et le Showcase.
- `./gradlew check` lance les tests du runtime et du plugin.

Les tests du runtime s'exécutent sur la cible `jvm`, et ceux du plugin compilent des projets fixtures `jvm` avec Gradle TestKit. Sous Windows, les cibles iOS ne sont ni liées ni testées : leur vérification se fait sur macOS.

### Essayer une version non publiée

Publiez-la sur `mavenLocal`, puis remplacez le dépôt GitHub Packages par `mavenLocal()` dans le projet consommateur :

```shell
./gradlew :jargon-runtime:publishToMavenLocal :jargon-gradle-plugin:publishToMavenLocal
```

### Publier une version

1. Mettez à jour `jargon` dans `gradle/libs.versions.toml` et la version citée dans ce README, puis mergez sur `main`.
2. Poussez le tag correspondant depuis `main` :

   ```shell
   git tag v0.1.0
   git push origin v0.1.0
   ```

Le workflow `Release` vérifie que le tag correspond à la version, lance les tests, puis publie sur GitHub Packages. Une version publiée ne peut pas être remplacée : une correction demande un nouveau numéro.

## Licence

[Apache 2.0](LICENSE)
