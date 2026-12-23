# Self-hosted iOS runner (MacBook Air)

The `iOS state-layer tests` job in `.github/workflows/tests.yml` runs on a self-hosted GitHub
Actions runner on the MacBook Air, because the hosted `xcode-27` image stopped picking up jobs
(issue #46). This repo is public, so the setup keeps code from outside the repo off the Mac.

## What keeps the Mac safe

| Guard | Where |
|---|---|
| Fork PRs skip the job, so their code never runs on the Mac | job-level `if:` in `tests.yml` |
| The job reads contents only, uses no secrets, and doesn't keep the token in `.git` | `permissions:` and `persist-credentials: false` in `tests.yml` |
| No `pull_request_target` anywhere | keep it that way in every workflow |
| Outside contributors need approval before any workflow runs | repo setting, step 6 below |
| The runner runs as its own standard user with nothing to take | steps 1 to 5 below |

A fork PR shows the iOS check as skipped, and GitHub counts a skipped required check as
passing. Review a fork PR's code and run `make ios-test` yourself before merging one.

## Setup

Run these yourself on the Mac. Steps marked *admin* need your own admin account.

1. *admin* **Prepare Xcode once for every user.** In your own account:

   ```sh
   sudo xcodebuild -license accept
   sudo xcodebuild -runFirstLaunch
   xcode-select -p   # should print the Xcode 27.x you want CI to use
   ```

   If `xcode-select -p` points at the Command Line Tools or another Xcode, fix it with
   `sudo xcode-select -s /Applications/Xcode.app/Contents/Developer` (use your Xcode 27 path).
   The job accepts any Xcode 27.x. To pin a different one, set the repository variable
   `IOS_XCODE_APP` (see "Switching back" below for where).

2. *admin* **Create the runner user.** System Settings > Users & Groups > Add User. Make it a
   **Standard** user (not Administrator), for example full name `GitHub Runner`, account name
   `ghrunner`, with a strong password you keep in your password manager. Don't sign it in to an
   Apple Account, and don't add SSH keys, keychain items or a GitHub sign-in to it.

3. **Get a registration token.** On GitHub: the HomeBar repo > Settings > Actions > Runners >
   **New self-hosted runner**, choose macOS and ARM64. The page shows download commands and a
   `config.sh` line with a short-lived token (it expires after about an hour).

4. **Install and register the runner as that user.** Log in to `ghrunner` (Fast User Switching
   from the menu bar is easiest), open Terminal there, and run the page's download commands in
   `~/actions-runner`. Then register it with the custom label the workflow looks for:

   ```sh
   cd ~/actions-runner
   ./config.sh --url https://github.com/collin-braeuning/HomeBar \
     --token <TOKEN FROM THE PAGE> \
     --name homebar-mac \
     --labels homebar-mac \
     --unattended
   ```

   `self-hosted`, `macOS` and `ARM64` are added automatically. The workflow needs all four.

5. **Run it as a service under that user.** Still in `ghrunner`'s Terminal:

   ```sh
   ./svc.sh install
   ./svc.sh start
   ./svc.sh status
   ```

   On macOS this is a launch agent, so it runs while `ghrunner` is logged in. The simulator also
   needs that login session. After a restart, log in to `ghrunner` once, then switch back to your
   own account with Fast User Switching; leave `ghrunner` logged in in the background. That
   session and the simulator use RAM, so expect the Mac to feel slower while a job runs.

   The first run in a new account creates the `iPhone Duo` simulator if it's missing, and fills
   the Swift package cache, so it's slower than later runs.

6. **Require approval for outside contributors.** On GitHub: Settings > Actions > General >
   "Approval for running fork pull request workflows from contributors" > **Require approval for
   all external contributors** > Save.

7. **Optional hardening.** Your home folder's top level is readable by other users by default
   (Documents, Desktop and Downloads are not). To close the rest, in your own account run
   `chmod 700 ~`.

Check it worked: Settings > Actions > Runners should show `homebar-mac` as Idle.

## When the Mac is off

Jobs for this runner wait in the queue while the Mac is asleep, off, or `ghrunner` is logged out,
and start once it's back. GitHub cancels a job that has waited 24 hours. Because the iOS check is
required on `main`, a PR can't merge until the Mac has run it.

## Switching back to the hosted image

No code change is needed. In Settings > Secrets and variables > Actions > Variables, add:

- `IOS_RUNNER_LABELS` = `["xcode-27"]`
- `IOS_XCODE_APP` = `/Applications/Xcode_27.1.app`

Delete both variables to send the job back to the Mac.

## Removing the runner

In `ghrunner`'s Terminal: `./svc.sh stop`, `./svc.sh uninstall`, then
`./config.sh remove --token <TOKEN>` with a removal token from Settings > Actions > Runners >
`homebar-mac` > Remove. Delete the `ghrunner` user afterwards if you like.
