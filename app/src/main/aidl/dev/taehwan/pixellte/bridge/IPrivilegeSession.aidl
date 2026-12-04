package dev.taehwan.pixellte.bridge;

interface IPrivilegeSession {
    void beginDelegation(String operationId);
    void endDelegation(String operationId);
    int getSlotIndex(String operationId, int subId);
    void resetIms(String operationId, int slotIndex);
    boolean isImsRegistered(String operationId, int subId);
    // Appended (keep transaction order stable): modem restart via ITelephony.rebootModem(slot).
    boolean restartModem(String operationId, int slotIndex);
}
