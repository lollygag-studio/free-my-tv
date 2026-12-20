# FreeMyTV, version maison

Fork de [Free My TV](https://github.com/simbasjungles/free-my-tv) (MIT), l'écran d'accueil de la Box TV, relié à Home Assistant.
La branche `maison` part d'une version publiée (v2.0.0) et reste la plus petite possible, pour suivre le projet sans conflit.

## Ce qui change

| Où | Quoi |
|---|---|
| `maison/` | Compilation sur Raspberry Pi (ARM64), dans un conteneur |
| `HomeAssistant.java`, `send_key.py`, `config.example.properties` | Nom court facultatif par bouton : `script.cinema=Cinéma` (à proposer au projet d'origine) |
| `HomeMedia.java`, `NowPlaying.java`, `DreamView.java` | Le lecteur Music Assistant (`home_assistant_media`) dans « En cours de lecture », avec sa pochette sur l'économiseur |
| `HomeAssistant.java` | Un `media_player` dans les boutons : OK = lecture/pause |
| `Look.java`, `app/assets/fonts/` | Le look Lollygag 98 (`look=lollygag98`), repris du thème Home Assistant de la maison : fond prune tramé, cartes à ombre dure, sélection corail, polices Pixelify Sans et Chakra Petch (licence OFL, fichiers à côté). Sans `look=`, rien ne change |
| `Look.java`, `HomeView.java` | En Lollygag 98 : logo « Lollygag TV », horloge en gros chiffres pixel, Home Assistant sur sa propre rangée du tiroir, icônes pixel choisies d'après l'icône HA (`mdi:…`) |
| `CroutonMood.java` | Crouton en tamagotchi sur l'accueil : il danse quand la musique joue, réagit au titre, dit bonjour au retour d'une appli, dort la nuit, parle de la météo. La vraie plante ne se manifeste que si elle a soif ; l'économiseur montre son état réel |
| `Crouton.java`, `app/assets/crouton/` | Crouton assis sur l'étagère avec sa réplique (`crouton=sensor.plante_etat,sensor.plante_replique`). Les images viennent du tableau de bord HA : `python3 -I maison/crouton_images.py <dossier des GIF>` après un changement de sprites |

## Compiler

```bash
maison/compiler.sh                          # produit FreeMyTV.apk
maison/compiler.sh tools/check.sh android   # compile et lance les tests
```

Le premier lancement télécharge les outils ; la compilation elle-même se fait sans réseau.

Trois fichiers restent sur la machine, ignorés par git :

- `config.properties` : ville, adresse de Home Assistant, boutons. **Ni jeton ni clé** : n'importe quelle appli de la box peut lire l'APK.
- `freemytv.keystore` : clé de signature. **À garder en lieu sûr**, hors du dépôt : sans elle, plus de mise à jour possible sans désinstaller.
- `FreeMyTV.apk`.

## Installer sur la box

Android refuse de mettre à jour une appli avec un APK signé par une autre clé. Si la box a déjà un FreeMyTV qui ne
vient pas de cette branche (l'APK officiel du projet, par exemple), il faut donc le désinstaller, ce qui efface ses
réglages. Dans l'ordre :

1. **Garder les réglages** : sur la box, *Réglages de l'accueil › Exporter les réglages* ; puis, depuis le Pi,
   `python3 tools/settings.py <IP> pull` en copie le fichier, car la désinstallation l'efface aussi.
2. **Rendre l'écran d'accueil d'origine** : *Écran d'accueil › Original*, et vérifier qu'il s'affiche. Sinon la box
   n'aurait plus d'écran d'accueil après l'étape 3.
3. **Désinstaller l'ancienne version** : `adb uninstall io.freemytv`.
4. **Installer la nôtre** : `adb install FreeMyTV.apk`, puis *Écran d'accueil › Free My TV* sur la box.
5. **Remettre les réglages** : `python3 tools/settings.py <IP> push`, puis *Réglages de l'accueil › Importer les réglages*.

Les mises à jour suivantes, signées avec `freemytv.keystore`, se font directement par `adb install -r FreeMyTV.apk`.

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

1. Carte pilotée par le Pi : l'appli lit un JSON et l'affiche. Des données seulement, jamais de code ni de commande,
   car l'appli peut piloter la box par ADB.
2. Écran web limité à une seule adresse, pour remplacer TV Bro dans le visualiseur.
