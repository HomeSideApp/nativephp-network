<?php

declare(strict_types=1);

namespace HomeSide\Network\Tests;

use HomeSide\Network\Events\NetworkStatusChanged;
use HomeSide\Network\Network;
use PHPUnit\Framework\TestCase;

final class NetworkTest extends TestCase
{
    protected function tearDown(): void
    {
        Network::reset();
    }

    public function test_without_the_bridge_status_is_offline(): void
    {
        $status = Network::status();

        $this->assertFalse($status['online']);
        $this->assertSame('none', $status['type']);
        $this->assertFalse(Network::isOnline());
    }

    public function test_a_faked_status_is_returned_as_given(): void
    {
        Network::fake(['online' => true, 'type' => 'wifi', 'metered' => false]);

        $this->assertTrue(Network::isOnline());
        $this->assertFalse(Network::isMetered());
        $this->assertSame('wifi', Network::status()['type']);
    }

    public function test_when_online_runs_immediately_when_the_device_is_online(): void
    {
        Network::fake(['online' => true]);

        $ran = false;
        Network::whenOnline(function () use (&$ran): void {
            $ran = true;
        });

        $this->assertTrue($ran);
    }

    public function test_when_online_waits_for_the_event_and_runs_once(): void
    {
        Network::fake(['online' => false]);

        $calls = 0;
        Network::whenOnline(function () use (&$calls): void {
            $calls++;
        });

        $this->assertSame(0, $calls, 'Sin conexión no corre todavía.');

        Network::handleStatusChange(new NetworkStatusChanged(true, 'wifi'));
        Network::handleStatusChange(new NetworkStatusChanged(true, 'wifi'));

        $this->assertSame(1, $calls, 'Corre una sola vez, no en cada evento.');
    }

    public function test_a_going_offline_event_does_not_run_anything(): void
    {
        Network::fake(['online' => false]);

        $calls = 0;
        Network::whenOnline(function () use (&$calls): void {
            $calls++;
        });

        Network::handleStatusChange(new NetworkStatusChanged(false, 'none'));

        $this->assertSame(0, $calls);
    }
}
