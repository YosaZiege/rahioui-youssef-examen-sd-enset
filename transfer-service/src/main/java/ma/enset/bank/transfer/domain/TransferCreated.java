package ma.enset.bank.transfer.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TransferCreated(UUID id, UUID beneficiaryId, String sourceRib, BigDecimal amount,
                              String description, Instant createdAt, TransferType type,
                              TransferStatus status) {}
