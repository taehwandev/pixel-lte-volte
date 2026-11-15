package dev.taehwan.pixellte.bridge;

import android.os.Bundle;
import android.os.IBinder;
import dev.taehwan.pixellte.bridge.IEmbeddedResult;

interface IEmbeddedServer {
    Bundle handshake(String challenge, IBinder clientToken);
    void execute(in Bundle request, IEmbeddedResult callback);
    boolean shutdownOwnedServer(String instanceId);
}
