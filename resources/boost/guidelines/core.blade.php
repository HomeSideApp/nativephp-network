## homeside/nativephp-network

Connectivity status and change events for NativePHP Mobile on **Android only**.
It answers two questions — is the device online right now, and tell me when that
changes — and nothing else. No quality measurement, no request retries, no
blocking `waitForOnline()`, no captive-portal probing.

- Static API: `HomeSide\Network\Network`.
- Event: `HomeSide\Network\Events\NetworkStatusChanged` with `online` (bool),
  `type` (`wifi`, `mobile`, `vpn`, `ethernet`, `none`) and `metered` (bool).
- Required permission, merged automatically: `android.permission.ACCESS_NETWORK_STATE`.
  The plugin reads the system's connectivity state; it opens no sockets.
- `online` requires both `NET_CAPABILITY_INTERNET` and `NET_CAPABILITY_VALIDATED`,
  so a captive portal reports offline instead of making retries fail silently.

### Usage

```php
use HomeSide\Network\Network;
use HomeSide\Network\Events\NetworkStatusChanged;

Network::status();     // ['online' => true, 'type' => 'wifi', 'metered' => false]
Network::isOnline();   // bool
Network::isMetered();  // bool, data may cost the user money

// Start the native listener once, and read the current state with it.
Network::listen();

// Livewire is not needed to hear the event on an EDGE screen.
#[On(NetworkStatusChanged::class)]
public function onNetwork(bool $online, string $type, bool $metered): void
{
    if ($online) {
        $this->drainQueue();
    }
}

// Runs once, either immediately or when the connection comes back.
Network::whenOnline(fn () => $this->drainQueue());
```

### JavaScript

```js
import { Status, Listen, OnNetworkStatusChanged } from 'homeside/nativephp-network';

await Listen();                                  // idempotent

const status = await Status();                    // { online, type, metered }

const unsubscribe = OnNetworkStatusChanged(({ online, type, metered }) => {
    if (online) {
        sync();
    }
});
```

### Testing without a device

```php
Network::fake(['online' => false, 'type' => 'none', 'metered' => false]);

// ... your code ...

Network::handleStatusChange(new NetworkStatusChanged(true, 'wifi'));

Network::reset();
```

Without the bridge — CLI, the test runner — `status()` reports **offline** on
purpose: assuming a connection that is not there hides exactly the bugs these
tests should catch.

### Gotchas

- Call `Network::listen()` once, from a place that always boots (a service
  provider, or the screen that needs events), not from every `mount()`: it is
  idempotent, but there is no reason to repeat it.
- Events reach only the live screen. A covered screen hears nothing, so read
  `status()` again in `onResume()`.
- This package reports state; retry policy belongs to your queue.
