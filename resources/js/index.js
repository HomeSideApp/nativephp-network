/**
 * JavaScript client for `homeside/nativephp-network`.
 *
 * One named export per bridge function in `nativephp.json`, plus a helper that
 * subscribes to the `NetworkStatusChanged` event the native side dispatches.
 */

const baseUrl = '/_native/api/call';

async function bridgeCall(method, params = {}) {
    const response = await fetch(baseUrl, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ method, params }),
    });

    return response.json();
}

/**
 * Current connectivity status.
 *
 * @returns {Promise<{ online: boolean, type: string, metered: boolean }>}
 */
export async function Status() {
    return bridgeCall('Network.Status');
}

/**
 * Starts listening for connectivity changes and returns the current status.
 * Idempotent: calling it twice does not register two native callbacks.
 *
 * @returns {Promise<{ online: boolean, type: string, metered: boolean }>}
 */
export async function Listen() {
    return bridgeCall('Network.Listen');
}

/**
 * Subscribes to `NetworkStatusChanged`.
 *
 * The event carries `{ online, type, metered }`. Returns a function that
 * unsubscribes, and does nothing harmful when the app is not running on a
 * device (no `window.Native`): the callback is simply never called.
 *
 * @param {(status: { online: boolean, type: string, metered: boolean }) => void} callback
 * @returns {() => void}
 */
export function OnNetworkStatusChanged(callback) {
    const eventName = 'HomeSide\\Network\\Events\\NetworkStatusChanged';

    if (typeof window === 'undefined' || !window.Native || typeof window.Native.on !== 'function') {
        return () => {};
    }

    window.Native.on(eventName, callback);

    return () => {
        if (typeof window.Native.off === 'function') {
            window.Native.off(eventName, callback);
        }
    };
}

export default {
    Status,
    Listen,
    OnNetworkStatusChanged,
};
