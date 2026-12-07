#!/usr/bin/env python3
"""Build a single-book offline package from the verified Maale source archive.

The complete archive is validated by the existing fail-closed pipeline. Only the
selected book is retained in the output package. The full temporary database is
created outside the repository and deleted when this process exits.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import sqlite3
import tempfile
from pathlib import Path

try:
    from tools.usfm_content_pipeline import build_from_archive
except ModuleNotFoundError:
    from usfm_content_pipeline import build_from_archive

TOKENIZER = "unicode61 remove_diacritics 0"
TOKENIZER_QUALIFICATION = "ENGINEERING_BASELINE_NOT_LINGUISTICALLY_QUALIFIED"
SCHEMA_VERSION = "1"


def sha256(path: Path) -> str:
    digest = hashlib.sha256()
    with path.open("rb") as stream:
        for chunk in iter(lambda: stream.read(65536), b""):
            digest.update(chunk)
    return digest.hexdigest()


def build_book_package(
    archive: Path,
    manifest: Path,
    registry: Path,
    book_id: str,
    output: Path,
    descriptor_path: Path,
) -> dict:
    book_id = book_id.upper()
    if len(book_id) != 3 or not book_id.isalnum():
        raise ValueError("book ID must be a three-character USFM identifier")
    if output.exists():
        raise FileExistsError("refusing to overwrite an existing book package")
    if descriptor_path.exists():
        raise FileExistsError("refusing to overwrite an existing descriptor")

    with tempfile.TemporaryDirectory(prefix="maale-full-source-") as temporary:
        full_database = Path(temporary) / "validated-full.sqlite"
        full_report = build_from_archive(archive, manifest, registry, full_database)
        source_manifest = json.loads(manifest.read_text(encoding="utf-8"))
        registry_data = json.loads(registry.read_text(encoding="utf-8"))
        registry_book = next(
            (book for book in registry_data["books"] if book["usfm_id"] == book_id),
            None,
        )
        if registry_book is None:
            raise ValueError("selected book is not in the frozen canonical registry")

        source = sqlite3.connect(full_database)
        try:
            metadata = source.execute(
                "SELECT key, value FROM metadata ORDER BY key"
            ).fetchall()
            book_row = source.execute(
                "SELECT book_order, book_id, canonical_name FROM books WHERE book_id = ?",
                (book_id,),
            ).fetchone()
            if book_row is None:
                raise ValueError("selected book is missing from the validated source database")
            verse_rows = source.execute(
                """SELECT id, edition_id, book_id, chapter, verse_ref, source_path,
                          source_sha256, parser_version, display_text, search_text
                   FROM verses WHERE book_id = ? ORDER BY id""",
                (book_id,),
            ).fetchall()
        finally:
            source.close()

    if not verse_rows:
        raise ValueError("selected book contains no validated verse records")

    output.parent.mkdir(parents=True, exist_ok=True)
    target = sqlite3.connect(output)
    try:
        target.execute("PRAGMA page_size=4096")
        target.execute("PRAGMA journal_mode=DELETE")
        target.execute("PRAGMA synchronous=FULL")
        target.execute("PRAGMA foreign_keys=ON")
        target.execute("CREATE TABLE metadata (key TEXT PRIMARY KEY, value TEXT NOT NULL)")
        target.execute("""CREATE TABLE books (
            book_order INTEGER PRIMARY KEY,
            book_id TEXT NOT NULL UNIQUE,
            canonical_name TEXT NOT NULL
        )""")
        target.execute("""CREATE TABLE verses (
            id INTEGER PRIMARY KEY,
            edition_id TEXT NOT NULL,
            book_id TEXT NOT NULL REFERENCES books(book_id),
            chapter INTEGER NOT NULL CHECK(chapter > 0),
            verse_ref TEXT NOT NULL,
            source_path TEXT NOT NULL,
            source_sha256 TEXT NOT NULL,
            parser_version TEXT NOT NULL,
            display_text TEXT NOT NULL,
            search_text TEXT NOT NULL,
            UNIQUE(edition_id, book_id, chapter, verse_ref)
        )""")
        target.execute("""CREATE VIRTUAL TABLE verse_fts USING fts5(
            search_text, content='verses', content_rowid='id',
            tokenize='unicode61 remove_diacritics 0'
        )""")
        target.executemany("INSERT INTO metadata(key,value) VALUES (?,?)", metadata)
        target.execute(
            "INSERT INTO books(book_order,book_id,canonical_name) VALUES (?,?,?)",
            book_row,
        )
        target.executemany(
            """INSERT INTO verses(
                id, edition_id, book_id, chapter, verse_ref, source_path,
                source_sha256, parser_version, display_text, search_text
            ) VALUES (?,?,?,?,?,?,?,?,?,?)""",
            verse_rows,
        )
        target.execute("INSERT INTO verse_fts(verse_fts) VALUES ('rebuild')")
        target.execute("PRAGMA user_version=1")
        target.commit()
        target.execute("VACUUM")
    finally:
        target.close()

    check = sqlite3.connect(output)
    try:
        chapter_count = check.execute(
            "SELECT count(DISTINCT chapter) FROM verses"
        ).fetchone()[0]
        verse_count = check.execute("SELECT count(*) FROM verses").fetchone()[0]
        fts_count = check.execute("SELECT count(*) FROM verse_fts").fetchone()[0]
        quick_check = check.execute("PRAGMA quick_check").fetchone()[0]
        if quick_check != "ok" or verse_count != fts_count:
            raise ValueError("single-book database integrity or FTS reconciliation failed")
    finally:
        check.close()

    database_bytes = output.stat().st_size
    database_sha = sha256(output)
    source_sha = source_manifest["source"]["archive_sha256"]
    metadata_map = dict(metadata)
    descriptor = {
        "editionId": source_manifest["source"]["edition_id"],
        "sourceArchiveSha256": source_sha,
        "databaseSha256": database_sha,
        "databaseBytes": str(database_bytes),
        "schemaVersion": SCHEMA_VERSION,
        "parserVersion": metadata_map["parser_version"],
        "bookCount": "1",
        "chapterCount": str(chapter_count),
        "verseCount": str(verse_count),
        "ftsCount": str(fts_count),
        "ftsTokenizer": TOKENIZER,
        "tokenizerQualification": TOKENIZER_QUALIFICATION,
    }
    descriptor_path.parent.mkdir(parents=True, exist_ok=True)
    descriptor_path.write_text(
        "".join(f"{key}={value}\n" for key, value in descriptor.items()),
        encoding="utf-8",
    )
    return {
        "status": "PASS",
        "book_id": book_id,
        "book_name": registry_book["canonical_name"],
        "source_archive_sha256": source_sha,
        "source_full_book_count": full_report["book_count"],
        "source_full_chapter_count": full_report["chapter_count"],
        "source_full_verse_marker_count": full_report["verse_record_count"],
        "book_count": 1,
        "chapter_count": chapter_count,
        "verse_count": verse_count,
        "fts_count": fts_count,
        "database_bytes": database_bytes,
        "database_sha256": database_sha,
        "scripture_text_emitted": False,
    }


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--archive", required=True, type=Path)
    parser.add_argument("--manifest", required=True, type=Path)
    parser.add_argument("--registry", required=True, type=Path)
    parser.add_argument("--book-id", required=True)
    parser.add_argument("--output", required=True, type=Path)
    parser.add_argument("--descriptor", required=True, type=Path)
    parser.add_argument("--report", type=Path)
    args = parser.parse_args()
    try:
        report = build_book_package(
            args.archive, args.manifest, args.registry, args.book_id,
            args.output, args.descriptor,
        )
    except (OSError, ValueError, KeyError, sqlite3.Error, StopIteration) as error:
        print(f"SINGLE-BOOK PACKAGE FAILED: {type(error).__name__}")
        return 2
    rendered = json.dumps(report, ensure_ascii=False, indent=2) + "\n"
    if args.report:
        args.report.parent.mkdir(parents=True, exist_ok=True)
        args.report.write_text(rendered, encoding="utf-8")
    else:
        print(rendered, end="")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
