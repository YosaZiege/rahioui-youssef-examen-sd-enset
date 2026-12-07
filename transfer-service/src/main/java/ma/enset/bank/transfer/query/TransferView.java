package ma.enset.bank.transfer.query;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import ma.enset.bank.transfer.domain.TransferCreated;
import ma.enset.bank.transfer.domain.TransferStatus;
import ma.enset.bank.transfer.domain.TransferType;

@Entity
public class TransferView {
    @Id
    private UUID id;
    private UUID beneficiaryId;
    private String sourceRib;
    @Column(precision = 19, scale = 2)
    private BigDecimal amount;
    private String description;
    private Instant createdAt;
    @Enumerated(EnumType.STRING)
    private TransferType type;
    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    protected TransferView() {}

    TransferView(TransferCreated event) {
        id = event.id();
        beneficiaryId = event.beneficiaryId();
        sourceRib = event.sourceRib();
        amount = event.amount();
        description = event.description();
        createdAt = event.createdAt();
        type = event.type();
        status = event.status();
    }

    public UUID getId() { return id; }
    public UUID getBeneficiaryId() { return beneficiaryId; }
    public String getSourceRib() { return sourceRib; }
    public BigDecimal getAmount() { return amount; }
    public String getDescription() { return description; }
    public Instant getCreatedAt() { return createdAt; }
    public TransferType getType() { return type; }
    public TransferStatus getStatus() { return status; }
    void setStatus(TransferStatus status) { this.status = status; }
}
