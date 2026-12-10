package net.industrialnexus.steelworks.client.wire;

import net.industrialnexus.steelworks.network.WiresPayload;
import net.industrialnexus.steelworks.wire.Connection;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

/** Os fios do mundo em que o jogador está, como o servidor mandou. Só a thread do cliente mexe. */
public final class ClientWires {
    private static final Set<Connection> CONNECTIONS = new LinkedHashSet<>();

    private ClientWires() {}

    public static void accept(WiresPayload payload) {
        if (payload.replace()) CONNECTIONS.clear();
        payload.removed().forEach(CONNECTIONS::remove);
        CONNECTIONS.addAll(payload.added());
        WireRenderer.retain();
    }

    public static void clear() {
        CONNECTIONS.clear();
        WireRenderer.clear();
    }

    public static Collection<Connection> all() {
        return Collections.unmodifiableSet(CONNECTIONS);
    }
}
