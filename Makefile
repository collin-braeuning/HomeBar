# HomeBar — entry points for both platforms.
#
# Every target here uses build state that is isolated from your IDEs, so a
# command-line run never fights an open Xcode or Android Studio session.
# Nothing in this file stops, restarts, or cleans IDE state.
#
# Run `make help` to list targets.

SHELL := /bin/bash
.DEFAULT_GOAL := help

IOS_DIR      := ios
ANDROID_DIR  := android

IOS_PROJECT  := HomeBar.xcodeproj
IOS_SCHEME   := HomeBar

# Override to target other hardware, e.g.  make ios-test SIMULATOR='iPhone 18 Pro'
SIMULATOR    ?= iPhone Duo
DESTINATION  := platform=iOS Simulator,name=$(SIMULATOR)

# The bundled catalog ships as two copies, one per platform. They must stay
# byte-identical; `make verify-catalog` is what enforces that.
CATALOG_IOS     := $(IOS_DIR)/HomeBar/Resources/catalog.json
CATALOG_ANDROID := $(ANDROID_DIR)/app/src/main/assets/catalog.json
NOTICES         := THIRD_PARTY_NOTICES.md
NOTICES_IOS     := $(IOS_DIR)/HomeBar/Resources/ThirdPartyNotices.txt
NOTICES_ANDROID := $(ANDROID_DIR)/app/src/main/assets/third-party-notices.txt

# Isolated build state. Git-ignored; safe to delete at any time.
BUILD_DIR    := $(CURDIR)/.build
IOS_DD       := $(BUILD_DIR)/derived-data
GRADLE_CACHE := $(BUILD_DIR)/gradle-cache

# Xcode validates Swift macro plugins by fingerprint and TCA pulls in five of
# them. The GUI resolves this with a "Trust & Enable" prompt; from the command
# line it needs this flag or the build fails before compiling anything.
XCB_FLAGS    := -skipMacroValidation -derivedDataPath $(IOS_DD) -quiet

# Extra xcodebuild settings for callers that need them. CI passes the
# CODE_SIGNING_* overrides here, so the workflow calls these targets rather than
# duplicating the xcodebuild invocation in YAML and letting the two drift.
XCB_EXTRA    ?=

# Rendered screenshots (SCI-026 to SCI-036 in specs/areas/screenshots-and-ci.md). Both renderers
# write here, on the machine that has that platform's toolchain, and `make screenshots-copy` copies
# a render into docs/screenshots/. The scenarios they render live in
# specs/contracts/screenshots/scenarios.json.
SHOTS_DIR         := $(BUILD_DIR)/screenshots
SHOTS_IOS_DIR     := $(SHOTS_DIR)/ios
SHOTS_ANDROID_DIR := $(SHOTS_DIR)/android
# The window sizes in scenarios.json are those of this device, so the render needs it, not SIMULATOR.
SHOTS_SIMULATOR   ?= iPhone 18 Pro

# Keeps the configuration cache and project-level lock files out of the copy
# Android Studio uses. See the note in `make help` about the shared build dir.
GRADLE_FLAGS := --project-cache-dir $(GRADLE_CACHE)

.PHONY: help test ios-test-turkish drawings verify-drawings verify-catalog verify-expectations verify-match-coverage verify-unit-coverage verify-screenshot-scenarios verify-ci-paths verify-firebase-boundary lint lint-ios lint-android format-android hooks stack-sync \
        ios-screenshots android-screenshots screenshots-copy ios-test android-test \
        ios-build-for-testing ios-test-without-building ios-test-turkish-without-building ios-build android-build ios-reporting-test android-reporting-test \
        android-release-build android-install ios-project ios-screenshots-duo clean

help: ## Show this help
	@echo "HomeBar targets:"
	@grep -hE '^[a-z][a-zA-Z0-9_-]*:.*?## ' $(MAKEFILE_LIST) \
	  | sort \
	  | awk 'BEGIN { FS = ":.*?## " } { printf "  %-17s %s\n", $$1, $$2 }'
	@echo ""
	@echo "Isolation: iOS uses its own DerivedData, so CLI and Xcode never collide."
	@echo "Android shares app/build with Studio — Gradle locks make that safe, but a"
	@echo "CLI run during a Studio sync may block until the sync finishes."

test: verify-catalog verify-drawings verify-conversion verify-references verify-expectations verify-match-coverage verify-unit-coverage verify-rule-coverage verify-copy verify-screenshot-scenarios verify-ci-paths verify-firebase-boundary ios-test ios-test-turkish android-test ## Run state-layer tests on both platforms

lint: lint-ios lint-android ## Lint both platforms (needs swiftlint and ktlint: brew bundle)

hooks: ## Lint every commit and check the stack on every push in this clone
	git config core.hooksPath .githooks

stack-sync: ## Update and push the current stack of pull requests (MAIN=1 also merges main in)
	@python3 -I scripts/stack.py sync $(if $(MAIN),--main)

lint-ios: ## Fail on any SwiftLint violation
	swiftlint lint --strict --quiet

# Tracked and new files only, so build output is never linted.
KOTLIN_FILES := git ls-files -z --cached --others --exclude-standard -- '$(ANDROID_DIR)/*.kt' '$(ANDROID_DIR)/*.kts'

lint-android: ## Fail on any ktlint violation
	$(KOTLIN_FILES) | xargs -0 ktlint --relative

format-android: ## Let ktlint fix what it can in the Kotlin sources
	$(KOTLIN_FILES) | xargs -0 ktlint --relative --format

verify-catalog: ## Fail if the catalog.json copies, or the notices copies, differ
	@if cmp -s '$(CATALOG_IOS)' '$(CATALOG_ANDROID)'; then \
	  echo "Catalog copies match."; \
	else \
	  echo "Catalog copies differ:"; \
	  echo "  $(CATALOG_IOS)"; \
	  echo "  $(CATALOG_ANDROID)"; \
	  echo "Edit one, then copy it over the other byte-for-byte."; \
	  exit 1; \
	fi
	@for copy in '$(NOTICES_IOS)' '$(NOTICES_ANDROID)'; do \
	  if ! cmp -s '$(NOTICES)' "$$copy"; then \
	    echo "$$copy differs from $(NOTICES)."; \
	    echo "Edit $(NOTICES), then copy it over the other two byte-for-byte."; \
	    exit 1; \
	  fi; \
	done; echo "Third-party notices match."

drawings: ## Write both apps' drawings.json from specs/data/drawings.json
	@python3 -I scripts/build-drawings.py

verify-drawings: ## Fail if the drawings have a fault, or an app's copy differs from their source
	@python3 -I scripts/build-drawings.py --check

verify-copy: ## Fail if a string in an area spec's Copy section is missing from either platform
	@python3 -I scripts/verify-copy.py

verify-rule-coverage: ## Fail if a skip-reporting rule names no fixture
	@python3 -I scripts/verify-rule-coverage.py

verify-screenshot-scenarios: ## Fail if specs/contracts/screenshots/scenarios.json breaks its contract
	@python3 -I scripts/verify-screenshot-scenarios.py

verify-ci-paths: ## Fail if the CI path rules break a recorded case (SCI-054)
	@python3 -I scripts/ci-changed-areas.py --self-test

verify-firebase-boundary: ## Fail if Firebase gets outside its boundary (SHL-064)
	@python3 -I scripts/verify-firebase-boundary.py

verify-conversion: ## Fail if catalog.json differs from what the IBA data files produce
	@python3 -I scripts/convert-iba-catalog.py --check

verify-references: ## Fail if a recipe references an ingredient the catalog does not contain
	@python3 -I scripts/verify-references.py

verify-match-coverage: ## Fail if a match fixture case lacks an engine test on either platform
	@python3 -I scripts/verify-match-coverage.py

verify-unit-coverage: ## Fail if a unit fixture case lacks a formatter test on either platform
	@python3 -I scripts/verify-unit-coverage.py

verify-expectations: ## Fail if a fixture in expectations.md lacks a state-layer test on either platform
	@python3 -I scripts/verify-expectations.py

ios-test: ## Run iOS tests; override device with SIMULATOR=
	cd $(IOS_DIR) && xcodebuild test \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  $(XCB_FLAGS) $(XCB_EXTRA)

ios-test-turkish: ## Run iOS tests with the process locale forced to Turkish (PAN-036)
	cd $(IOS_DIR) && xcodebuild test \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  -testLanguage tr -testRegion TR \
	  $(XCB_FLAGS) $(XCB_EXTRA)

# CI builds once and runs the suite twice (default locale, then Turkish), rather than letting each
# `xcodebuild test` plan its own build. Locally `make ios-test` is still the one-shot target.
ios-build-for-testing: ## Build the iOS test bundle once, without running it (CI)
	cd $(IOS_DIR) && xcodebuild build-for-testing \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  $(XCB_FLAGS) $(XCB_EXTRA)

ios-test-without-building: ## Run the iOS tests from a prior ios-build-for-testing (CI)
	cd $(IOS_DIR) && xcodebuild test-without-building \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  $(XCB_FLAGS) $(XCB_EXTRA)

ios-test-turkish-without-building: ## Turkish-locale run from a prior ios-build-for-testing (CI)
	cd $(IOS_DIR) && xcodebuild test-without-building \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  -testLanguage tr -testRegion TR \
	  $(XCB_FLAGS) $(XCB_EXTRA)

ios-screenshots: verify-screenshot-scenarios ## Render the scenario screenshots on iOS into .build/screenshots/ios
	rm -rf '$(SHOTS_IOS_DIR)' && mkdir -p '$(SHOTS_IOS_DIR)'
	cd $(IOS_DIR) && TEST_RUNNER_HOMEBAR_SCREENSHOT_DIR='$(SHOTS_IOS_DIR)' xcodebuild test \
	  -project $(IOS_PROJECT) \
	  -scheme HomeBarScreenshots \
	  -destination 'platform=iOS Simulator,name=$(SHOTS_SIMULATOR)' \
	  $(XCB_FLAGS) $(XCB_EXTRA)

ios-build: ## Build the iOS app without running tests
	cd $(IOS_DIR) && xcodebuild build \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -destination '$(DESTINATION)' \
	  $(XCB_FLAGS) $(XCB_EXTRA)

# The fold is set with hinge, from the Brewfile. See docs/screenshots/README.md.
HINGE ?= hinge
ios-screenshots-duo: ## Capture iOS screenshots on iPhone Duo at each fold pose (needs hinge: brew bundle)
	@command -v '$(HINGE)' >/dev/null 2>&1 || { \
	  echo "error: hinge is not installed. It folds the iPhone Duo simulator for this target." >&2; \
	  echo "  Run 'brew bundle' from the repo root, or set HINGE=/path/to/hinge." >&2; \
	  exit 1; }
	$(MAKE) ios-build SIMULATOR='iPhone Duo'
	scripts/capture-duo-screenshots.sh \
	  --app '$(IOS_DD)/Build/Products/Debug-iphonesimulator/HomeBar.app'

# The reporting test builds (SCI-064). Only these two targets turn the flag on. Both make a release
# build, which sends real crashes and reports.
IOS_FIREBASE_CONFIG := $(IOS_DIR)/HomeBar/Resources/GoogleService-Info.plist

ios-reporting-test: ## Build the release app with "Test crash" and "Test error" (DESTINATION= for a phone)
	@test -f '$(IOS_FIREBASE_CONFIG)' || { \
	  echo "error: $(IOS_FIREBASE_CONFIG) is missing, and the reporting test build needs it." >&2; exit 1; }
	cd $(IOS_DIR) && xcodebuild build \
	  -project $(IOS_PROJECT) \
	  -scheme $(IOS_SCHEME) \
	  -configuration Release \
	  -destination '$(DESTINATION)' \
	  -skipMacroValidation -derivedDataPath $(BUILD_DIR)/reporting-test -quiet \
	  SWIFT_ACTIVE_COMPILATION_CONDITIONS='$$(inherited) REPORTING_TEST' $(XCB_EXTRA)

android-reporting-test: ## Assemble the release APK with "Test crash" and "Test error", debug-signed
	cd $(ANDROID_DIR) && ./gradlew $(GRADLE_FLAGS) :app:assembleRelease -PreportingTest

ios-project: ## Regenerate HomeBar.xcodeproj from project.yml
	cd $(IOS_DIR) && xcodegen generate

android-test: ## Run Android tests (Circuit presenters)
	cd $(ANDROID_DIR) && ./gradlew $(GRADLE_FLAGS) :app:testDebugUnitTest

android-screenshots: verify-screenshot-scenarios ## Render the scenario screenshots on Android into .build/screenshots/android
	rm -rf '$(SHOTS_ANDROID_DIR)' && mkdir -p '$(SHOTS_ANDROID_DIR)'
	cd $(ANDROID_DIR) && HOMEBAR_SCREENSHOT_DIR='$(SHOTS_ANDROID_DIR)' ./gradlew $(GRADLE_FLAGS) \
	  :app:testDebugUnitTest -Pscreenshots --tests 'com.homebar.screenshots.*'

# Which platforms to copy, e.g.  make screenshots-copy PLATFORM=ios
# Empty copies every platform that has a render in .build/screenshots/.
PLATFORM ?=

screenshots-copy: verify-screenshot-scenarios ## Copy a local render into docs/screenshots/ (PLATFORM=ios|android, default both found)
	@python3 -I scripts/copy-screenshots.py $(PLATFORM)

android-build: ## Assemble the debug APK
	cd $(ANDROID_DIR) && ./gradlew $(GRADLE_FLAGS) :app:assembleDebug

android-release-build: ## Assemble the release APK
	cd $(ANDROID_DIR) && ./gradlew $(GRADLE_FLAGS) :app:assembleRelease

android-install: ## Install the debug APK on a running device or emulator
	cd $(ANDROID_DIR) && ./gradlew $(GRADLE_FLAGS) :app:installDebug

clean: ## Remove only the isolated build state, never your IDE caches
	rm -rf $(BUILD_DIR)
	@echo "Removed $(BUILD_DIR)."
	@echo "Xcode DerivedData and Android Studio's Gradle caches were left alone."
