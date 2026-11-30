import 'dart:io';

import 'package:path/path.dart' as p;

/// Boîte d'arrivée des PDF envoyés par les autres applis
/// (menu « Partager » ou « Ouvrir avec » d'Android).
///
/// Le côté Android (android/.../ReceiveActivity.kt) copie chaque fichier
/// reçu dans son propre sous-dossier :
///
///     <dossier de l'appli>/partages/<lot>/<Nom du livre>.pdf
///
/// Tant que la copie n'est pas finie, le fichier se termine par « .part » et
/// il est ignoré. Une fois importé, son sous-dossier est supprimé.
class SharedInbox {
  SharedInbox(String appSupportDir) : dir = p.join(appSupportDir, folderName);

  /// Même nom dans ReceiveActivity.kt (INBOX_DIR).
  static const folderName = 'partages';

  /// Copie interrompue (téléphone éteint, appli tuée) : jetée après ce délai.
  static const _staleAfter = Duration(hours: 6);

  final String dir;

  /// Fichiers prêts à importer, du plus ancien au plus récent.
  Future<List<File>> pending() async {
    final root = Directory(dir);
    if (!await root.exists()) return const [];
    final ready = <File>[];
    final batches = (await root.list().toList()).whereType<Directory>().toList()
      ..sort((a, b) => a.path.compareTo(b.path));
    for (final batch in batches) {
      final files = (await batch.list().toList()).whereType<File>();
      final pdfs = files.where((f) => !f.path.endsWith('.part')).toList();
      if (pdfs.isNotEmpty) {
        ready.addAll(pdfs);
      } else if (await _isStale(batch)) {
        await _deleteQuietly(batch);
      }
    }
    return ready;
  }

  /// Retire un fichier une fois importé (ou refusé) avec son sous-dossier.
  Future<void> remove(File file) async {
    final batch = file.parent;
    // Sécurité : on ne supprime jamais autre chose qu'un lot de la boîte.
    if (p.equals(batch.parent.path, dir)) await _deleteQuietly(batch);
  }

  /// Vide toute la boîte d'arrivée (« Tout effacer »).
  Future<void> clear() => _deleteQuietly(Directory(dir));

  Future<bool> _isStale(Directory batch) async {
    try {
      final modified = (await batch.stat()).modified;
      return DateTime.now().difference(modified) > _staleAfter;
    } catch (_) {
      return true;
    }
  }

  static Future<void> _deleteQuietly(Directory folder) async {
    try {
      if (await folder.exists()) await folder.delete(recursive: true);
    } catch (_) {
      // Déjà supprimé : rien à faire.
    }
  }
}
