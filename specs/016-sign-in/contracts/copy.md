# Contract: Screen Copy — Account (016)

Every new string, written once, in 002's tone: calm statements of fact. `scripts/verify-copy.py`
checks every string here on both platforms once this file is added to its list (task T034).
One string per row, because `verify-copy.py` skips a row holding more than one.

## Destination

| Element | String |
|---|---|
| Destination label | `Account` |

## Signed out

| Element | String |
|---|---|
| Explanation under the buttons | `Signing in is optional. HomeBar works the same without an account.` |
| Signing in (spoken while busy) | `Signing in` |
| Sign-in failed | `Couldn't sign in. Check your connection and try again.` |
| Signed out by the server | `You've been signed out.` |
| Account deleted | `Your account was deleted.` |
| No configuration in this build | `Sign-in isn't set up in this build.` |

## Provider buttons

On iOS, Apple's button (`SignInWithAppleButton`) and Google's (`GoogleSignInButton`) draw their own
title, so those titles aren't in the app's source. On Android, both buttons are drawn by the app
following each provider's button guidelines and carry these titles. Three columns, so the copy
check doesn't look for them on iOS:

| Element | Android string | iOS |
|---|---|---|
| Apple button | `Sign in with Apple` | drawn by `AuthenticationServices` |
| Google button | `Sign in with Google` | drawn by the GoogleSignIn SDK |

## Signed in

| Element | String |
|---|---|
| Provider line, Apple | `Signed in with Apple` |
| Provider line, Google | `Signed in with Google` |
| Sign out button | `Sign out` |
| Delete button | `Delete account` |
| Deleting (spoken while busy) | `Deleting your account` |
| Delete failed | `Couldn't delete your account. Check your connection and try again.` |

## Sign-out confirmation

| Element | String |
|---|---|
| Title | `Sign out?` |
| Message | `Your bar stays on this device for when you sign back in. While you're signed out, you'll start with an empty bar.` |
| Cancel | `Cancel` |

The confirm button reuses `Sign out`.

## Delete confirmation

| Element | String |
|---|---|
| Title | `Delete your account?` |
| Message | `Your account and everything saved to it will be deleted from HomeBar's server and this device. This can't be undone.` |

The confirm button reuses `Delete account`, styled destructive; Cancel reuses `Cancel`.
