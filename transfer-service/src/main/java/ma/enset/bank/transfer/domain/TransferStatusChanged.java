package ma.enset.bank.transfer.domain;

import java.util.UUID;

public record TransferStatusChanged(UUID id, TransferStatus status) {}
