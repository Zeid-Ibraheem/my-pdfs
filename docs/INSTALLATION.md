# Installer My PDFs

[← Retour au README](../README.md)

## 1. Le serveur (sur la machine allumée 24 h/24, avec Tailscale)

```bash
git clone https://github.com/Zeid-Ibraheem/my-pdfs.git
cd my-pdfs/server
./install.sh
```

Le script affiche à la fin l'**adresse** et le **jeton** à saisir dans l'appli. Détails : [server/README.md](server/README.md).

## 2. L'appli

Avec [Obtainium](https://github.com/ImranR98/Obtainium) : « Ajouter une appli », colle l'adresse du dépôt GitHub, puis « Installer ». Les mises à jour arrivent de la même façon, sans câble.

Pour développer (sur le PC) : Flutter **3.47.5** (la version utilisée par GitHub, voir `.github/workflows/`) et le SDK Android.

```bash
cd my-pdfs
./setup.sh                 # paquets, signature, verrous anti-fuite, vérification du code (relançable)
flutter run                # essai sur le téléphone (débogage USB ou sans fil)
tools/release.sh minor     # nouvelle version, puis : git push origin main vX.Y.Z
```

Une version installée par `flutter run` est signée avec la clé de test du PC : Android refusera de la mettre à jour avec la version publiée. Voir [signature-android.md](signature-android.md), « Passage du câble à Obtainium ».

Puis dans l'appli : onglet **Réglages** > adresse + jeton > « Tester et enregistrer ». Tailscale doit être actif sur le téléphone, dans le même profil que l'appli.

## Dépannage

| Problème | Solution |
| --- | --- |
| `pdfrx requires Flutter >= 3.47` | `flutter upgrade` puis `./setup.sh` |
| « Serveur injoignable » | Tailscale activé sur le téléphone ? Serveur allumé ? `systemctl status my-pdfs` sur le serveur |
| « Jeton refusé » | Recopie le jeton : `sed -n 's/^MYPDFS_TOKEN=//p' ~/my-pdfs-data/server.env` |
| Erreur de compilation native (NDK) | Android Studio > SDK Manager > SDK Tools > NDK |
| `flutter test` : « No compiler configured » | pdfrx compile PDFium pour le PC pendant les tests : `sudo pacman -S --needed clang lld llvm` |
| `minSdkVersion` trop bas | `android/app/build.gradle.kts` : `minSdk = 24` |
