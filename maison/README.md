# FreeMyTV, version maison

Fork de [Free My TV](https://github.com/simbasjungles/free-my-tv) (MIT), l'écran d'accueil de la Box TV, relié à Home Assistant.
La branche `maison` part d'une version publiée (v2.0.0) et reste la plus petite possible, pour suivre le projet sans conflit.

## Ce qui change

| Où | Quoi |
|---|---|
| `maison/` | Compilation sur Raspberry Pi (ARM64), dans un conteneur |
| `HomeAssistant.java`, `send_key.py`, `config.example.properties` | Nom court facultatif par bouton : `script.cinema=Cinéma` (à proposer au projet d'origine) |

## Compiler

```bash
maison/compiler.sh                          # produit FreeMyTV.apk
maison/compiler.sh tools/check.sh android   # compile et lance les tests
```

Le premier lancement télécharge les outils ; la compilation elle-même se fait sans réseau.

Trois fichiers restent sur la machine, ignorés par git :

- `config.properties` : ville, adresse de Home Assistant, boutons. **Ni jeton ni clé** : n'importe quelle appli de la box peut lire l'APK.
- `freemytv.keystore` : clé de signature. **À sauvegarder** : sans elle, plus de mise à jour possible sans désinstaller.
- `FreeMyTV.apk`.

## Installer sur la box

Une version signée avec une autre clé (celle du projet, par exemple) doit être désinstallée d'abord :

1. *Réglages › Exporter*, puis `python3 tools/settings.py <IP> pull` pour garder une copie.
2. Repasser l'écran d'accueil en **Original**, et vérifier qu'il s'affiche, **avant** de désinstaller.
3. Installer l'APK (`adb install -r FreeMyTV.apk`), puis rechoisir *Free My TV* comme écran d'accueil.
4. Remettre les réglages : `tools/settings.py <IP> push`, puis *Importer*.

Jeton Home Assistant : un utilisateur dédié, **non administrateur**, accès local seulement. Puis
`python3 tools/send_key.py <IP> home_assistant_token`, qui le demande sans l'afficher et l'envoie dans l'espace privé de l'appli.
Les boutons s'activent ensuite dans *Réglages › Home Assistant*.

## Suivre le projet d'origine

```bash
git fetch upstream --tags
git merge <nouvelle version>     # sur la branche maison
maison/compiler.sh tools/check.sh android
```

## Suite prévue

1. Carte Music Assistant (pochette, titre, pause).
2. Carte pilotée par le Pi : l'appli lit un JSON et l'affiche. Des données seulement, jamais de code ni de commande,
   car l'appli peut piloter la box par ADB.
3. Écran web limité à une seule adresse, pour remplacer TV Bro dans le visualiseur.
