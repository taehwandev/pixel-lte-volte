package dev.taehwan.pixellte.bridge;

import android.os.Bundle;

interface IEmbeddedResult {
    oneway void onResult(String operationId, in Bundle result);
}
