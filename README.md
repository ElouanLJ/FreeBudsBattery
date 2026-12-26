# FreeBuds Battery

Prototype Android pour un widget compact des Huawei FreeBuds SE 2.

## Compilation de l'APK
Le workflow GitHub Actions compile automatiquement l'application à chaque push sur `main`. Il est également lançable manuellement depuis l'onglet **Actions**. L'APK debug est disponible dans les artefacts du workflow.

## État du prototype
- Widget compact à fond transparent.
- Affichage prévu pour écouteur gauche, écouteur droit et boîtier.
- Les valeurs restent à `--` tant qu'une donnée individuelle fiable n'est pas disponible.
- Android peut exposer un niveau Bluetooth générique sans identifier l'écouteur concerné.

Ce prototype ne lit pas encore les données internes de Huawei AI Life : il faudra tester le comportement réel des FreeBuds SE 2 sur le téléphone pour déterminer si leurs niveaux individuels sont accessibles.
