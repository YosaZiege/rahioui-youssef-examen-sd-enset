package ma.enset.bank.transfer.domain;

public enum TransferStatus {
    PENDING, EXECUTED, REJECTED, CANCELED;

    boolean canMoveTo(TransferStatus target) {
        return this == PENDING && target != null && target != PENDING;
    }
}
