# Sécurité

## Niveau 2 : dépôt public, serveur privé

- **Le serveur** n'écoute que sur l'adresse du VPN (Tailscale) et exige un jeton secret à chaque requête. Il n'est jamais joignable depuis Internet ni depuis le réseau local (`server/README.md`).
- **Le code est public** : aucune donnée personnelle dans le dépôt (noms de machines, adresses, comptes, jetons, clés). L'adresse du serveur et le jeton se saisissent dans les Réglages de l'appli et restent sur le téléphone.
- **L'APK publié est signé**, toujours avec la même clé, gardée hors du dépôt (`docs/signature-android.md`). Android refuse toute mise à jour signée avec une autre clé.
- **Les fichiers reçus d'autres applis** (« Partager », « Ouvrir avec ») ne sont pas crus sur parole : nom nettoyé (pas de dossier, pas de caractère spécial), copie dans un dossier privé de l'appli, puis même vérification qu'un import normal (en-tête PDF, empreinte SHA-256 pour les doublons). Voir `ReceiveActivity.kt` et `lib/data/shared_inbox.dart`.

## Les verrous

| Quand | Quoi |
|---|---|
| Avant chaque commit | `scripts/check-public.sh` (liste noire personnelle, adresses MAC, adresses du VPN, fichiers sensibles) puis gitleaks (mots de passe, jetons) |
| Sur chaque message de commit | les mêmes vérifications, et pas de ligne `Co-Authored-By` ni `Claude-Session` |
| Avant chaque push | tout l'historique, ce qui rattrape un `git commit --no-verify` |
| Sur GitHub | `public-safety.yml` revérifie l'historique à chaque push ; `release.yml` refuse de publier un APK signé avec une autre clé |

La liste noire vit hors du dépôt, dans `~/.config/homelab/blacklist.txt` (modèle : `config/blacklist.example.txt`). Mise en place : `scripts/install-hooks.sh` (lancé par `setup.sh`).

## En cas de fuite

1. **Considérer le secret comme compromis**, même si le commit est supprimé aussitôt : des robots analysent GitHub en continu.
2. **Le remplacer immédiatement** (jeton du serveur : réinstaller le serveur en génère un nouveau).
3. **Ensuite seulement**, nettoyer l'historique et forcer l'envoi.

## Signaler un problème

Pour une faille, utiliser le signalement privé de GitHub (onglet *Security*, « Report a vulnerability ») plutôt qu'un ticket public.
