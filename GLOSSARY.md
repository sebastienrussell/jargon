# Jargon

Librairie Kotlin Multiplatform de localisation dont les textes sont déclarés dans un fichier JSON unique, où toutes les langues d'un même texte sont côte à côte.

## Language

**Translation file**:
Le fichier JSON qui déclare toutes les Keys et leurs Translations ; seule source de vérité des textes en v1.
_Avoid_: strings file, resource file, catalogue

**Key**:
Identifiant d'un texte localisable, déclaré dans le Translation file, écrit en lowerCamelCase et éventuellement préfixé de Groups (`welcomeText`, `onboarding.welcomeTitle`).
_Avoid_: id, string name, label

**Group**:
Segment d'une Key qui précède un `.` et rassemble plusieurs Keys sous un même nom (`onboarding` dans `onboarding.welcomeTitle`). Un nom ne peut pas être à la fois une Key et un Group.
_Avoid_: namespace, section, category

**Accessor**:
Le point d'accès typé généré pour une Key : une propriété si la Key n'a aucun Placeholder, une fonction dont les paramètres sont ses Placeholders sinon (`Jargon.welcomeText`, `Jargon.greeting(name = …)`).
_Avoid_: getter, string resource, R.string

**Translation**:
Le texte d'une Key pour une Locale donnée.
_Avoid_: value, string, wording

**Locale**:
Tag BCP 47 identifiant une langue, avec une région optionnelle (`fr`, `fr-CA`).
_Avoid_: language, lang, culture

**Supported locale**:
Une Locale pour laquelle le Translation file contient au moins une Translation.
_Avoid_: available language, enabled locale

**Default locale**:
La Supported locale utilisée en dernier recours ; chaque Key a obligatoirement une Translation pour elle.
_Avoid_: base language, fallback language

**Effective locale**:
La Locale à partir de laquelle toutes les Keys sont résolues : la Forced locale si elle existe, sinon la première Locale préférée de l'utilisateur qui correspond à une Supported locale, sinon la Default locale. Les préférences sont prises dans l'ordre, et chacune correspond d'abord exactement, puis par sa langue seule, avant de passer à la suivante.
_Avoid_: current language, active locale, app locale

**Forced locale**:
La Locale choisie par l'app, par exemple depuis un sélecteur de langue, qui remplace les préférences de l'utilisateur pour déterminer l'Effective locale.
_Avoid_: current locale, override locale, selected language

**Fallback chain**:
L'ordre dans lequel les Locales sont essayées, à partir de l'Effective locale, pour trouver la Translation d'une Key : région, puis langue seule, puis Default locale (`fr-CA` → `fr` → Default locale).
_Avoid_: resolution order, cascade

**Placeholder**:
Segment nommé d'une Translation, écrit `{name}`, remplacé par une valeur fournie à l'exécution.
_Avoid_: argument, variable, token

**Plural Key**:
Une Key dont le texte dépend d'un nombre ; chacune de ses Translations est un ensemble de Plural forms.
_Avoid_: plural string, quantity string, countable key

**Plural form**:
Un des textes d'une Translation de Plural Key, choisi selon le nombre et les règles de pluriel de la Locale de cette Translation (`one`, `other`).
_Avoid_: variant, quantity, plural case

**Exact form**:
Une Plural form réservée à un nombre précis (`=0`), prioritaire sur les autres.
_Avoid_: zero form, special case, override

**Showcase**:
L'application Android qui démontre l'usage de la librairie.
_Avoid_: sample, demo app, example
