# Quickstart: Sign-in and Account Identity (016)

How to check each part by hand once it is built. Automated checks are in tasks.md.

## Part 1 — Active owner and the move (no backend needed)

1. `make test` on the Mac and `make android-test` on the PC pass, including
   `RecordMergeTests` / `RecordMergeTest` (every case in `specs/contracts/fixtures/record-merge.json`)
   and `make verify-merge-coverage`.
2. Install over an existing build that has a saved bar, favorites and a unit: everything is still
   there, and there is no Account destination yet. Behaviour is identical to `main`.

## Part 2 — Sign in and sign out (needs part 0 and the local config)

Setup: fill `ios/Config/secrets.xcconfig` (from `secrets.example.xcconfig`) on the Mac and the
`homebar.*` keys in `android/local.properties` on the PC. Debug build.

1. **Not set up**: with the config emptied, Account says "Sign-in isn't set up in this build." and
   every other screen works.
2. **Signed out is unchanged**: airplane mode, launch. The Recipes list opens with the saved bar.
   No sign-in prompt anywhere except Account.
3. **Sign in keeps the bar**: mark gin and Campari, favorite the Negroni, choose oz. Account → Sign
   in with Google → confirm. Account shows "Signed in with Google" and the email. Ingredients still
   shows gin and Campari, the Negroni is still a favorite, units still oz.
4. **Apple**: sign out, then Sign in with Apple and choose Hide My Email. Account shows the relay
   address. On Android, Apple opens a browser page and returns to the app.
5. **Cancel and offline**: cancel the provider sheet: still signed out, no message. Airplane mode,
   tap a button: "Couldn't sign in. Check your connection and try again."
6. **Offline while signed in**: airplane mode, relaunch: signed in, data shown, everything works.
7. **Sign out**: confirmation text matches `contracts/copy.md`; confirm: the bar is empty; sign
   back in with the same account: the bar returns. Mark lime while signed out, sign back in: lime
   is added to the account's bar (newest change wins).
8. **Another account's data stays hidden**: sign out, sign in with the other provider (different
   email): the first account's bar is not shown.
9. **Switch off**: a release build shows only Recipes and Ingredients.
10. **Screenshots**: Account at compact and expanded, signed out, signed in and not set up, on both
    platforms, committed under `docs/screenshots/`.

## Part 3 — Delete account (needs the function deployed)

1. Signed in with Google with gin owned: Account → Delete account → confirmation text matches →
   confirm. "Your account was deleted."; signed out; signing in again with Google gives an empty
   new account; the Supabase dashboard no longer lists the old user.
2. Signed in with Apple: Delete asks Apple to confirm once more; after deletion, Settings → Apple
   ID → Sign in with Apple no longer lists HomeBar.
3. Airplane mode → Delete → confirm: "Couldn't delete your account. Check your connection and try
   again."; still signed in; nothing removed.
4. Signed in on two devices; delete on one; reopen the other: it signs out with "You've been signed
   out." and no longer holds that account's records.
