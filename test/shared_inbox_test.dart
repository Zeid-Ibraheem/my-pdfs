import 'dart:io';

import 'package:flutter_test/flutter_test.dart';
import 'package:my_pdfs/data/shared_inbox.dart';
import 'package:path/path.dart' as p;

void main() {
  late Directory root;
  late SharedInbox inbox;

  setUp(() async {
    root = await Directory.systemTemp.createTemp('inbox_test');
    inbox = SharedInbox(root.path);
  });

  tearDown(() async {
    if (await root.exists()) await root.delete(recursive: true);
  });

  Future<File> put(String batch, String name) async {
    final file = File(p.join(inbox.dir, batch, name));
    await file.create(recursive: true);
    await file.writeAsString('%PDF-1.7');
    return file;
  }

  test('boîte absente : rien à importer', () async {
    expect(await inbox.pending(), isEmpty);
  });

  test('ignore les copies pas finies (.part)', () async {
    await put('1700000000000-0', 'Livre.pdf.part');
    final ready = await put('1700000000001-0', 'Autre livre.pdf');
    final pending = await inbox.pending();
    expect(pending.map((f) => f.path), [ready.path]);
  });

  test('garde le vrai nom du fichier (il devient le titre)', () async {
    await put('1700000000000-0', 'Cours de réseaux.pdf');
    final pending = await inbox.pending();
    expect(p.basename(pending.single.path), 'Cours de réseaux.pdf');
  });

  test('remove supprime le lot, et seulement lui', () async {
    final a = await put('1700000000000-0', 'A.pdf');
    final b = await put('1700000000000-1', 'B.pdf');
    await inbox.remove(a);
    expect(await a.parent.exists(), isFalse);
    expect(await b.exists(), isTrue);
  });

  test('remove refuse un fichier hors de la boîte', () async {
    final outside = File(p.join(root.path, 'ailleurs', 'X.pdf'));
    await outside.create(recursive: true);
    await inbox.remove(outside);
    expect(await outside.exists(), isTrue);
  });

  test('clear vide tout', () async {
    await put('1700000000000-0', 'A.pdf');
    await inbox.clear();
    expect(await Directory(inbox.dir).exists(), isFalse);
  });
}
