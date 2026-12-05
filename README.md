# homeside/nativephp-network

Connectivity status and change events for [NativePHP for Mobile](https://nativephp.com/mobile) apps.

NativePHP ships no network event of its own, so an offline-first app has no way to
learn that the connection came back: the usual workaround is asking the user to
leave the screen and come back. This plugin answers two questions — *is the
device online right now* and *tell me when that changes* — and nothing else.

**Android today.** iOS is declared in the manifest and the event carries the same
shape, so wiring `NWPathMonitor` later will not change this API.

## Requirements

- PHP 8.3+
- `nativephp/mobile` 4.9+
- Android `minSdk` 26 (the package declares it)

## Install

```bash
composer require homeside/nativephp-network
php artisan native:install --force
```

`native:install` copies the Kotlin bridge and merges the manifest, which is what
adds the `ACCESS_NETWORK_STATE` permission — the plugin reads the system's
connectivity state, it does not open sockets of its own.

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
| iOS | declared in the manifest, `NWPathMonitor` pending |
| Tests | PHP unit (status, `whenOnline`, fake/reset) + CI on 8.3 and 8.4 |
| License | MIT |

## License

MIT. See [LICENSE](LICENSE).
