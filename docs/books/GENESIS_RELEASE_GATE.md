# Genesis — First Book Integration Gate

**Status:** IMPLEMENTATION IN PROGRESS — NOT MERGED / NOT RELEASE-ACCEPTED  
**Implementation PR:** #67  
**Target branch:** main  
**Book:** Genesis (GEN), canonical book 1 of 66  
**Edition:** 2008 Maale Full Bible (MDYTWF / mdyeth)  
**Source archive SHA-256:** 4d08dbde11d34c33c630986a59282bcf85bfdd21799c20f97f3b93ef39a32d11

## 1. Content and package boundary

The public repository retains source manifests, hashes, parser code and study-guide metadata only. CI retrieves the exact source archive, validates the complete 66-book archive with the existing fail-closed pipeline, builds a temporary full-source database outside the checkout, and retains only Genesis in a one-book SQLite/FTS5 package.

The Genesis database and descriptor are generated under the ignored Android build directory and added only to the **debug/test APK**. They are not committed as USFM, SQLite, or derived scripture data. At first use, the app verifies the database digest and metadata, then installs it into app-private storage. This debug packaging path is not a production content-delivery design.

## 2. Genesis feature scope

- Source-native chapter and verse references, with all 50 chapters required.
- Verse-by-verse offline reader and chapter navigation.
- Book introduction, historical-context note, purpose, themes and outline.
- Per-chapter summary, lesson, reflection prompt and multiple-choice knowledge check.
- Answer feedback and persisted quiz score.
- Device-local notes, bookmarks and highlights.
- Chapter reading completion and lesson completion tracking.
- Offline FTS5 search.
- In-app source attribution, CC BY-SA 4.0 link and a text-formatting modification notice.

The study guide is original editorial learning material, separate from the licensed scripture text. It is not presented as scripture or as a specialist-approved commentary.

## 3. Required acceptance evidence

| Gate | Required evidence | State |
|---|---|---|
| Source identity | Exact archive SHA-256 and source-manifest match | Pending PR CI |
| Source integrity | Full archive, member hashes, CRC, UTF-8 and USFM structural checks | Pending PR CI |
| Genesis package | Exactly 1 book, 50 chapters, non-empty verse records, FTS count equal to verse count | Pending PR CI |
| Android build | Lint, unit tests, instrumentation compilation and debug APK | Pending PR CI |
| Device acceptance | API 35 emulator verifies all 50 chapters, study material and local persistence | Pending PR CI |
| APK integrity | APK artifact and SHA-256 checksum from the accepted PR head | Pending PR CI |
| Merge | Exact-head checks pass and PR is mergeable | Not authorized until gates pass |
| Next book | Genesis accepted and merged | BLOCKED until above gates pass |

## 4. Explicit limitations

- Maale-language/Ethiopic-script specialist review remains deferred; no linguistic or orthographic sign-off is claimed.
- The current FTS5 unicode61 tokenizer is an engineering baseline and has not been linguistically qualified for Maale.
- The existing USFM extraction pipeline is conservative plain-text extraction, not a complete rich-USFM renderer; it does not yet render all source footnotes, cross-references, figures or character styling.
- The chapter study material is editorial and has not yet received independent theological or language-specialist review.
- The APK produced by this workstream is a debug/device-test build, not a signed production release.

## 5. Book-by-book release rule

Genesis is the only book in this workstream. Do not begin Exodus until the Genesis source package, all 50 chapters, verse access, study features, Android device tests and APK checksum have passed on the exact PR head and the accepted change is merged to main.
