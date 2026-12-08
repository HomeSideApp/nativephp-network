<?php

declare(strict_types=1);

namespace HomeSide\Network\Events;

/**
 * Fired every time the device's connectivity changes.
 *
 * It carries the full state rather than just "online": the type and `metered`
 * are what the app needs to decide whether uploading a photo is a good idea,
 * and asking for them again would cost another bridge call.
 */
final class NetworkStatusChanged
{
    public function __construct(
        public readonly bool $online,
        public readonly string $type = 'none',
        public readonly bool $metered = false,
    ) {}
}
