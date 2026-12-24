# Règles de pluriel CLDR embarquées par le plugin

Le plugin contient les règles de pluriel CLDR et n'embarque dans le code généré que celles des Supported locales. S'appuyer sur chaque plateforme n'était pas possible partout : Android n'expose `PluralRules` qu'à partir de l'API 24 alors que Jargon cible la 21, et la JVM n'a rien d'intégré sans ajouter ICU4J. Embarquer les règles donne le même résultat sur toutes les cibles, sans dépendance supplémentaire pour l'app, dans la continuité de l'ADR-0002. En contrepartie, Jargon doit suivre lui-même les mises à jour de CLDR.
