<?php

declare(strict_types=1);

namespace HomeSide\Network;

use HomeSide\Network\Events\NetworkStatusChanged;

/**
 * Device connectivity state.
 *
 * `status()` asks the bridge; events announce the changes. Without the query, a
 * screen that boots without a connection would know nothing until something
 * changes — which is exactly the case that breaks offline-first.
 */
final class Network
{
    /** @var array{online: bool, type: string, metered: bool}|null */
    private static ?array $fake = null;

    /** @var list<callable> */
    private static array $whenOnline = [];

    /**
     * @return array{online: bool, type: string, metered: bool}
     */
    public static function status(): array
    {
        if (self::$fake !== null) {
            return self::$fake;
        }

        if (! function_exists('nativephp_call')) {
            // Outside the native runtime (host app tests, artisan): with no
            // bridge there is no way to know, and assuming offline is the
            // conservative answer.
            return ['online' => false, 'type' => 'none', 'metered' => false];
        }

        $raw = nativephp_call('Network.Status', '{}');
        $decoded = is_string($raw) ? json_decode($raw, true) : null;

        return [
            'online' => (bool) (is_array($decoded) ? ($decoded['online'] ?? false) : false),
            'type' => is_array($decoded) && is_string($decoded['type'] ?? null) ? $decoded['type'] : 'none',
            'metered' => (bool) (is_array($decoded) ? ($decoded['metered'] ?? false) : false),
        ];
    }

    /**
     * Starts listening for changes and returns the current state.
     *
     * Idempotent on the bridge side: calling it from every `mount()` does not
     * register two callbacks, which would mean one event per callback.
     *
     * @return array{online: bool, type: string, metered: bool}
     */
    public static function listen(): array
    {
        if (self::$fake !== null || ! function_exists('nativephp_call')) {
            return self::status();
        }

        try {
            nativephp_call('Network.Listen', '{}');
        } catch (\Throwable) {
            // Best effort: when the bridge is missing (tests, plugin not
            // installed) the screen that boots must not break because of it.
        }

        return self::status();
    }

    public static function isOnline(): bool
    {
        return self::status()['online'];
    }

    public static function isMetered(): bool
    {
        return self::status()['metered'];
    }

    /**
     * Runs `$callback` once, when the connection comes back.
     *
     * When the device is already online it runs immediately. This is the piece
     * that keeps every app from having to listen for the event and carry its
     * own flag.
     */
    public static function whenOnline(callable $callback): void
    {
        if (self::isOnline()) {
            $callback();

            return;
        }

        self::$whenOnline[] = $callback;
    }

    /**
     * Called from the event listener; not part of the host app's public API.
     */
    public static function handleStatusChange(NetworkStatusChanged $event): void
    {
        if (! $event->online || self::$whenOnline === []) {
            return;
        }

        $pending = self::$whenOnline;
        self::$whenOnline = [];

        foreach ($pending as $callback) {
            $callback();
        }
    }

    /**
     * Fakes a network state for tests.
     *
     * @param  array{online?: bool, type?: string, metered?: bool}|null  $status
     */
    public static function fake(?array $status = null): void
    {
        self::$fake = $status === null ? null : [
            'online' => (bool) ($status['online'] ?? false),
            'type' => (string) ($status['type'] ?? 'none'),
            'metered' => (bool) ($status['metered'] ?? false),
        ];
    }

    public static function reset(): void
    {
        self::$fake = null;
        self::$whenOnline = [];
    }
}
