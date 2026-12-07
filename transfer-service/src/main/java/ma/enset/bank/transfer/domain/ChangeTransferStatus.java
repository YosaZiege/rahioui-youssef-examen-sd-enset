package ma.enset.bank.transfer.domain;

import java.util.UUID;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record ChangeTransferStatus(@TargetAggregateIdentifier UUID id, TransferStatus status) {}
