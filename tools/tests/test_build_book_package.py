import json
import sqlite3
import tempfile
import unittest
import zipfile
import hashlib
from pathlib import Path

from tools.build_book_package import build_book_package


class SingleBookPackageTests(unittest.TestCase):
    def test_selected_book_isolated_from_verified_source(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            archive = root / "source.zip"
            files = {
                "GEN.usfm": b"\\id GEN Genesis\n\\c 1\n\\v 1 SYNTHETIC_GENESIS_ONE\n\\v 2 SYNTHETIC_GENESIS_TWO\n\\c 2\n\\v 1 SYNTHETIC_GENESIS_THREE\n",
                "EXO.usfm": b"\\id EXO Exodus\n\\c 1\n\\v 1 SYNTHETIC_EXODUS_ONE\n",
            }
            with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as package:
                for name, data in files.items():
                    package.writestr(name, data)
            archive_sha = hashlib.sha256(archive.read_bytes()).hexdigest()
            manifest = {
                "source": {
                    "edition_id": "synthetic-edition",
                    "archive_sha256": archive_sha,
                    "archive_bytes": archive.stat().st_size,
                },
                "structural_validation": {
                    "chapter_count": 3,
                    "verse_marker_lines": 4,
                    "represented_verse_spans_including_ranges": 4,
                    "verse_range_marker_instances": 0,
                },
                "source_files": [
                    {
                        "path": name,
                        "book_id": name[:3],
                        "bytes": len(data),
                        "sha256": hashlib.sha256(data).hexdigest(),
                    }
                    for name, data in files.items()
                ],
            }
            registry = {"books": [
                {"order": 1, "usfm_id": "GEN", "canonical_name": "Genesis"},
                {"order": 2, "usfm_id": "EXO", "canonical_name": "Exodus"},
            ]}
            manifest_path = root / "manifest.json"
            registry_path = root / "registry.json"
            manifest_path.write_text(json.dumps(manifest), encoding="utf-8")
            registry_path.write_text(json.dumps(registry), encoding="utf-8")
            output = root / "genesis.sqlite"
            descriptor = root / "manifest.properties"
            report = build_book_package(
                archive, manifest_path, registry_path, "GEN", output, descriptor
            )
            self.assertEqual(report["status"], "PASS")
            self.assertEqual(report["book_count"], 1)
            self.assertEqual(report["chapter_count"], 2)
            self.assertEqual(report["verse_count"], 3)
            self.assertEqual(report["source_full_book_count"], 2)
            self.assertTrue(descriptor.is_file())
            self.assertIn("bookCount=1", descriptor.read_text(encoding="utf-8"))
            db = sqlite3.connect(output)
            try:
                self.assertEqual(
                    db.execute("SELECT book_id FROM books").fetchall(), [("GEN",)]
                )
                self.assertEqual(
                    db.execute("SELECT count(*) FROM verses WHERE book_id='GEN'").fetchone()[0],
                    3,
                )
                self.assertEqual(
                    db.execute("SELECT count(*) FROM verse_fts").fetchone()[0], 3
                )
                self.assertEqual(
                    db.execute(
                        "SELECT count(*) FROM verse_fts WHERE verse_fts MATCH 'SYNTHETIC_GENESIS_TWO'"
                    ).fetchone()[0],
                    1,
                )
            finally:
                db.close()

    def test_unknown_book_is_rejected(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            archive = root / "source.zip"
            data = b"\\id GEN Genesis\\n\\c 1\\n\\v 1 SYNTHETIC_GENESIS\\n"
            with zipfile.ZipFile(archive, "w", zipfile.ZIP_DEFLATED) as package:
                package.writestr("GEN.usfm", data)
            manifest = {
                "source": {
                    "edition_id": "synthetic-edition",
                    "archive_sha256": hashlib.sha256(archive.read_bytes()).hexdigest(),
                    "archive_bytes": archive.stat().st_size,
                },
                "structural_validation": {
                    "chapter_count": 1,
                    "verse_marker_lines": 1,
                    "represented_verse_spans_including_ranges": 1,
                    "verse_range_marker_instances": 0,
                },
                "source_files": [{
                    "path": "GEN.usfm", "book_id": "GEN", "bytes": len(data),
                    "sha256": hashlib.sha256(data).hexdigest(),
                }],
            }
            manifest_path = root / "manifest.json"
            registry_path = root / "registry.json"
            manifest_path.write_text(json.dumps(manifest), encoding="utf-8")
            registry_path.write_text(json.dumps({"books": [
                {"order": 1, "usfm_id": "GEN", "canonical_name": "Genesis"}
            ]}), encoding="utf-8")
            with self.assertRaisesRegex(ValueError, "selected book is not"):
                build_book_package(
                    archive, manifest_path, registry_path, "TOB",
                    root / "out.sqlite", root / "manifest.properties"
                )


if __name__ == "__main__":
    unittest.main()
