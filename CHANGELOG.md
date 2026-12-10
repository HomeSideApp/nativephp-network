# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and this project adheres
to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). The tag is the
source of truth: there is no `version` field in `composer.json`.

## [Unreleased]

## [1.0.0] - 2026-12-08

First published version.

### Added

- `Network::status()`, `Network::isOnline()` and `Network::isMetered()`:
  connectivity state read through the bridge.
- `Network::listen()`: starts the native `ConnectivityManager` callback,
  idempotently, and returns the current state.
- `NetworkStatusChanged` event carrying `online`, `type` and `metered`.
- `Network::whenOnline()`: runs a callback once, either immediately or when the
  connection comes back.
- `Network::fake()` and `Network::reset()` for tests without a device.
- `ACCESS_NETWORK_STATE` declared through the plugin manifest, so the compiler
  merges it into the app.
- `resources/js/index.js` — a JavaScript client with one named export per bridge
  function (`Status`, `Listen`) plus `OnNetworkStatusChanged()`, so Inertia +
  Vue/React apps can call the plugin without Livewire.
- Laravel Boost guidelines under `resources/boost/guidelines/core.blade.php`.
- `extra.nativephp.manifest` and a `support` block in `composer.json`.

### Changed

- The Kotlin bridge lives under `resources/android/src/`, in the vendor-namespaced
  package `com.homeside.network` instead of the first-party
  `com.nativephp.network`, so it cannot collide with an official plugin.
- `nativephp.json` declares `"platforms": ["android"]` and `android.min_version`
  29 (NativePHP's baseline), and no longer advertises iOS bridge functions with
  no Swift implementation. The event contract is unchanged.
- Every comment and docblock is in English.

[Unreleased]: https://github.com/HomeSideApp/nativephp-network/compare/v1.0.0...HEAD
[1.0.0]: https://github.com/HomeSideApp/nativephp-network/releases/tag/v1.0.0
