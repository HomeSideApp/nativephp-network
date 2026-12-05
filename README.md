# homeside/nativephp-network

Connectivity status and change events for NativePHP apps.

**Android today.** iOS is declared in the manifest and the event carries the same
shape, so adding `NWPathMonitor` later does not change the API.

```php
use HomeSide\Network\Network;

Network::status();   // ['online' => true, 'type' => 'wifi', 'metered' => false]
Network::isOnline();
Network::isMetered();

// Run something once, when the connection is back.
Network::whenOnline(fn () => $this->drainQueue());
```

```php
use HomeSide\Network\Events\NetworkStatusChanged;

#[On(NetworkStatusChanged::class)]
public function onNetwork(bool $online, string $type, bool $metered): void
{
    if ($online) {
        $this->load(force: true);
    }
}
```

## Status

Scaffold (N2). The Kotlin listener and the event dispatch are next; the dispatch
copies `CameraCoordinator`'s transport instead of inventing one. See
`odd/tasks/nativephp-network.md` in the HomeSide repo for the phase list.
