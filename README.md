# homeside/nativephp-network

Connectivity status and change events for [NativePHP for Mobile](https://nativephp.com/mobile) apps.

NativePHP ships no network event of its own, so an offline-first app has no way to
learn that the connection came back: the usual workaround is asking the user to
leave the screen and come back. This plugin answers two questions — *is the
device online right now* and *tell me when that changes* — and nothing else.

**Android today.** The manifest declares the plugin as Android-only, and the
event carries the same shape an iOS implementation will, so wiring
`NWPathMonitor` later will not change this API.

## Requirements

- PHP 8.3+
- `nativephp/mobile` 4.9+
- Android `minSdk` 29 (the package declares it, matching NativePHP's baseline)

## Install

```bash
composer require homeside/nativephp-network
php artisan native:install --force
```

`native:install` copies the Kotlin bridge and merges the manifest, which is what
adds the `ACCESS_NETWORK_STATE` permission — the plugin reads the system's
connectivity state, it does not open sockets of its own.

## Permissions

| Platform | Permission | Why |
|---|---|---|
| Android | `android.permission.ACCESS_NETWORK_STATE` | Reads `ConnectivityManager` state and receives change callbacks |
| iOS | none | `NWPathMonitor` needs no declaration |

No other permission is requested, and nothing here sends data anywhere.

## Status

```php
use HomeSide\Network\Network;

Network::status();
// ['online' => true, 'type' => 'wifi', 'metered' => false]

Network::isOnline();   // bool
Network::isMetered();  // bool — data may cost the user money
```

`type` is one of `wifi`, `mobile`, `vpn`, `ethernet` or `none`.

`online` requires both `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED`:
a captive portal leaves the device with a network that cannot reach anything, and
reporting "online" there would make your retries fail for no visible reason.

## Reacting to changes

```php
use HomeSide\Network\Events\NetworkStatusChanged;

#[On(NetworkStatusChanged::class)]
public function onNetwork(bool $online, string $type, bool $metered): void
{
    if ($online) {
        $this->load(force: true);      // pull the delta
        $this->drainQueue();           // push what was written offline
    }
}
```

## Running something once the connection is back

```php
use HomeSide\Network\Network;

Network::whenOnline(fn () => $this->drainQueue());
```

If the device is already online it runs immediately; otherwise it waits for the
next `online` event and runs exactly once. This is the piece that keeps every app
from having to carry its own "was offline" flag.

## Usage (JavaScript)

For Inertia + Vue/React apps, `resources/js/index.js` exports every bridge
function:

```js
import { Status, Listen, OnNetworkStatusChanged } from 'homeside/nativephp-network';

await Listen();                       // idempotent; start the native listener

const status = await Status();        // { online, type, metered }

const unsubscribe = OnNetworkStatusChanged(({ online, type, metered }) => {
    if (online) {
        sync();
    }
});
```

`OnNetworkStatusChanged()` returns the function that unsubscribes. Outside a
device build (no `window.Native`) it is a no-op, so the module imports safely
anywhere.

## Testing

```php
Network::fake(['online' => false, 'type' => 'none', 'metered' => false]);

// ... your code ...

Network::handleStatusChange(new NetworkStatusChanged(true, 'wifi'));
```

`fake(null)` and `Network::reset()` restore the real bridge. Without the bridge —
CLI, the test runner — `status()` reports **offline**, on purpose: assuming a
connection that is not there hides exactly the bugs these tests should catch.

## What this package does not do

- **No quality or speed measurement.** The platform's estimates are unreliable
  enough that reporting them is worse than saying nothing.
- **No automatic request retries.** That belongs to your queue, not to the
  connectivity layer; this package only reports state.
- **No blocking `waitForOnline()`.** It invites freezing the UI.
- **No captive-portal detection.** That needs a real HTTP probe, which is out of
  scope for a state plugin.

For the queue side — durable writes, idempotency keys, retry classification —
see `homeside/laravel-outbox` (separate package, no server contract required).

## Status of this repository

| | |
|---|---|
| Android | status + event, verified on the emulator |
| iOS | not implemented; the manifest declares the plugin as Android-only, so an iOS build simply does not compile this plugin |
| Tests | PHP unit (status, `whenOnline`, fake/reset) + CI on 8.3 and 8.4 |
| Livewire v3 / v4 | `#[On(NetworkStatusChanged::class)]` and `Network::listen()` from `mount()` |
| Inertia + Vue / React | `resources/js/index.js`: `Status()`, `Listen()`, `OnNetworkStatusChanged()` |
| License | MIT |

## AI guidelines

`resources/boost/guidelines/core.blade.php` ships Laravel Boost guidelines, so
an AI assistant working in a host app knows the methods, the event payload and
the one permission this plugin needs. They load with `php artisan boost:install`.

## Support

Open an issue at
[HomeSideApp/nativephp-network](https://github.com/HomeSideApp/nativephp-network/issues).
Version history lives in [CHANGELOG.md](CHANGELOG.md).

## Versioning

This package follows [Semantic Versioning 2.0.0](https://semver.org). A version
is `MAJOR.MINOR.PATCH` — `1.0.0`, never `v1.0.0`: the `v` belongs to the git tag
name (`v1.0.0`), a version-control convention, not to the version. The tag is the
source of truth: `composer.json` carries no `version` field, and Composer derives
`1.0.0` from it.

| Change | Bump |
|---|---|
| Removing or renaming a public method, a bridge-function name, an event class or the Kotlin entry point | **major** |
| A new method, bridge function, event or optional option | **minor** |
| A bug fix or internal change with no API difference | **patch** |

The first stable version is `1.0.0`, tagged `v1.0.0`; there is no `0.y.z` line.
Pre-releases are versions like `1.0.0-rc.1`, tagged `v1.0.0-rc.1`.

## License

MIT. See [LICENSE](LICENSE).
