# KrolekGram

Independent modified Telegram client for Android.

KrolekGram is based on [exteraGram](https://github.com/exteraSquad/exteraGram),
which is based on [Telegram for Android](https://github.com/DrKLO/Telegram).
It is a different version and is not affiliated with or endorsed by the
exteraGram authors.

Licensed under the GNU GPL v3 or later, with the additional terms in
[ADDITIONAL_TERMS.md](ADDITIONAL_TERMS.md). See [LICENSE](LICENSE).

## Build

1. Get your own API id and hash: https://core.telegram.org/api/obtaining_api_id
2. Create `API_KEYS` in the project root (see the original exteraGram README
   for the format) and a signing keystore.
3. `./gradlew assembleLiteRelease` (the lite flavor has no plugin support).

Source: https://github.com/matveibodyaka-ux/KrolekGram
