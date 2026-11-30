# Signature de l'APK Android

Android n'installe une mise à jour que si elle est signée avec **la même clé** que la version déjà installée. C'est ce qui permet la mise à jour sans câble (Obtainium). Règle commune à toutes mes applis : une seule clé de publication, gardée hors du dépôt.

`android/app/build.gradle.kts` est réglé par `tools/signature_android.py` : sur GitHub, l'APK est signé avec la clé des secrets ; sur le PC, sans ces variables, avec la clé de test habituelle.

## Donner la clé à GitHub (une fois, depuis le dossier du dépôt)

Remplace `CLE` par le chemin de ton fichier de clé (`.jks`) et `ALIAS` par son alias.

```
base64 -w0 CLE | gh secret set ANDROID_KEYSTORE_BASE64
gh secret set ANDROID_KEYSTORE_PASSWORD     # demande le mot de passe, rien dans l'historique
gh secret set ANDROID_KEY_PASSWORD          # le même mot de passe
gh secret set ANDROID_KEY_ALIAS --body ALIAS
gh variable set ANDROID_CERT_SHA256 --body "$(keytool -list -v -keystore CLE -alias ALIAS | grep -m1 'SHA256:' | awk '{print $2}' | tr -d ':' | tr 'A-F' 'a-f')"
gh secret set HOMELAB_BLACKLIST < ~/.config/homelab/blacklist.txt
```

`release.yml` refuse de publier si l'APK n'est pas signé avec la clé dont l'empreinte est `ANDROID_CERT_SHA256`.

## Publier une version

```
tools/release.sh minor      # nouveautés : 0.9.0 -> 0.10.0 (patch : corrections)
git push origin main v0.10.0
```

GitHub construit l'APK signé et le publie dans une Release ; Obtainium le propose sur le téléphone.

## Passage du câble à Obtainium

Une appli installée par `flutter run` est signée avec la clé de test du PC. Android refusera de la remplacer par la version publiée : il faut la désinstaller une fois, ce qui efface ses données sur le téléphone. Avant :

1. Réglages > envoyer tous les livres sur le serveur (ceux qui ne sont que sur le téléphone seraient perdus).
2. Réglages > « Sauvegarder maintenant » (base de l'appli copiée sur le serveur).

Après l'installation par Obtainium : Réglages > adresse + jeton du serveur, puis « Restaurer la dernière sauvegarde ».
