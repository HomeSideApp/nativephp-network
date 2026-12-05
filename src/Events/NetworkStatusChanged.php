<?php

declare(strict_types=1);

namespace HomeSide\Network\Events;

/**
 * Se dispara cada vez que cambia la conectividad del dispositivo.
 *
 * Lleva el estado completo y no sólo "online": el tipo y el `metered` son lo que
 * la app necesita para decidir si conviene subir una foto, y preguntarlos de
 * nuevo costaría otra llamada al bridge.
 */
final class NetworkStatusChanged
{
    public function __construct(
        public readonly bool $online,
        public readonly string $type = 'none',
        public readonly bool $metered = false,
    ) {}
}
