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
        // The bridge delivers the event by class; this is where the callbacks
        // `whenOnline()` accumulated while there was no connection are drained.
        Event::listen(
            NetworkStatusChanged::class,
            static fn (NetworkStatusChanged $event) => Network::handleStatusChange($event),
        );
    }
}
