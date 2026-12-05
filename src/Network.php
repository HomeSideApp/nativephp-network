<?php

declare(strict_types=1);

namespace HomeSide\Network;

use HomeSide\Network\Events\NetworkStatusChanged;

/**
 * Estado de conectividad del dispositivo.
 *
 * `status()` consulta al bridge; los eventos avisan de los cambios. Sin la
 * consulta, una pantalla que arranca sin red no sabría nada hasta que algo
 * cambie, que es justo el caso que rompe el offline-first.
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
            // Fuera del runtime nativo (tests de la app, artisan): sin bridge no
            // hay forma de saberlo, y asumir offline es lo conservador.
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
     * Empieza a escuchar cambios y devuelve el estado actual.
     *
     * Idempotente en el bridge: llamarlo en cada `mount()` no registra dos
     * callbacks, que sería un evento por cada uno.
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
            // Best effort: si el bridge no está (tests, plugin no instalado), la
            // pantalla que arranca no puede romperse por eso.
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
     * Ejecuta `$callback` una sola vez cuando la conexión vuelva.
     *
     * Si ya hay conexión corre en el acto. Es la pieza que evita que cada app
     * tenga que escuchar el evento y llevar su propia bandera.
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
     * Se llama desde el listener del evento; no es API pública de la app.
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
     * Simula un estado de red para tests.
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
