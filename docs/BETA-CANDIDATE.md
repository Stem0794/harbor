# Harbor 0.2.0-beta01 : candidat de validation

Code 11, préparé à partir du dépôt `Stem0794/harbor` à `f6cb2865` (0.2.0-alpha08, code 10). Travail sur `beta/*` uniquement. Il ne s'agit ni d'une bêta signée ni d'une publication.

## Parcours corrigés

- Navigation : les barres système ne recouvrent plus les contrôles en bas, notamment en navigation à trois boutons (#27). Un long bilan d'import défile.
- Import : la session du ViewModel survit à la recréation de l'activité. Une rotation ne recopie pas les fichiers et ne relance pas automatiquement l'installateur. Une relance manuelle explicite reste possible. La mort du processus n'est pas couverte.
- Traitements par lot : une annulation interrompt le lot ; les actions suivantes ne partent pas. Une action déjà démarrée dans le système n'est pas annulée rétroactivement.
- Création d'un profil : l'impossibilité d'ouvrir l'assistant système est signalée au lieu de fermer l'application. Aucun changement de droit ou du fonctionnement des opérations administratives.
- Écran Advanced : quitter un panneau pendant une opération libère son état occupé ; un résultat tardif n'affiche pas de succès et un double appui ne lance pas un second traitement. Les tests injectent un backend local sans appeler d'opération privilégiée.

## Vérification avant distribution

1. Installer une mise à jour par-dessus la version F-Droid existante, avec la signature et le processus de distribution habituels. Vérifier la conservation des données. Aucun certificat ni secret de signature n'est nécessaire pour lire ce rapport.
2. Sur un Android de test, vérifier navigation par gestes et à trois boutons, rotation en plein import, longues listes, reprise explicite de l'installation et tailles de police grandes.
3. Vérifier le parcours normal du profil professionnel sur un appareil dédié : assistant présent/absent, refus utilisateur, retour, disponibilité de Work et actualisation des deux listes. Tester Advanced en quitter/revenir et un lot interrompu sans attendre de retour arrière du système.
4. Si le test dépend d'un constructeur, indiquer son modèle et sa version Android. La compilation des tests d'instrumentation ne prouve pas qu'ils s'exécutent sur un appareil.

Le code de provisionnement, l'application, les importations, les écrans et la couche de politiques ont été examinés. La revue n'établit pas l'absence de tout bug. Aucun tag, aucun déploiement, aucune branche par défaut modifiée.

## Résultats Linux, SDK 36, JDK 17

87 tests JVM sans échec, compilation des sources de tests Android et rapport lint sans erreur (20 avertissements). Après résolution des dépendances verrouillées manquant au cache hors ligne, l'assemblage release isolé a réussi. Le manifeste vérifié indique com.monstera.harbor, version 0.2.0-beta01 (11), Android min 29, cible 36. Le contrôle des permissions du dépôt passe. APK release non signé (apksigner confirme l'absence de signature), SHA-256 `ad46d4045957797c8b0d348ea0ca665ee86649c1d35eee2efa013f30445f4792`. Ne pas l'utiliser comme une mise à jour F-Droid. Aucun essai instrumenté ni physique.
