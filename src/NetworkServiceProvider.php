<?php

declare(strict_types=1);

namespace HomeSide\Network;

use HomeSide\Network\Events\NetworkStatusChanged;
use Illuminate\Support\Facades\Event;
use Illuminate\Support\ServiceProvider;

final class NetworkServiceProvider extends ServiceProvider
{
    public function boot(): void
    {
        // El bridge entrega el evento por clase; acá se vacían los callbacks de
        // `whenOnline()` acumulados mientras no había conexión.
        Event::listen(
            NetworkStatusChanged::class,
            static fn (NetworkStatusChanged $event) => Network::handleStatusChange($event),
        );
    }
}
