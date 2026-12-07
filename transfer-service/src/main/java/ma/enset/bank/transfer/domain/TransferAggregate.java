package ma.enset.bank.transfer.domain;

import static org.axonframework.modelling.command.AggregateLifecycle.apply;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class TransferAggregate {
    public static final String INVALID_TRANSFER = "INVALID_TRANSFER";
    public static final String INVALID_AMOUNT = "INVALID_AMOUNT";
    public static final String INSUFFICIENT_BALANCE = "INSUFFICIENT_BALANCE";
    public static final String INVALID_TRANSITION = "INVALID_TRANSITION";
    private static final BigDecimal MINIMUM = new BigDecimal("100.00");

    @AggregateIdentifier
    private UUID id;
    private UUID beneficiaryId;
    private String sourceRib;
    private BigDecimal amount;
    private String description;
    private Instant createdAt;
    private TransferType type;
    private TransferStatus status;

    protected TransferAggregate() {}

    @CommandHandler
    public TransferAggregate(CreateTransfer cmd) {
        if (cmd.beneficiaryId() == null || cmd.type() == null || cmd.createdAt() == null
                || cmd.sourceRib() == null || !cmd.sourceRib().matches("[0-9]{24}")
                || (cmd.description() != null && cmd.description().length() > 255)) {
            throw reject(INVALID_TRANSFER);
        }
        if (cmd.amount() == null || cmd.amount().compareTo(MINIMUM) <= 0
                || cmd.amount().stripTrailingZeros().scale() > 2) {
            throw reject(INVALID_AMOUNT);
        }
        if (!hasSufficientBalance(cmd.sourceRib(), cmd.amount())) {
            throw reject(INSUFFICIENT_BALANCE);
        }
        apply(new TransferCreated(cmd.id(), cmd.beneficiaryId(), cmd.sourceRib(),
                cmd.amount().setScale(2), cmd.description(), cmd.createdAt(), cmd.type(), TransferStatus.PENDING));
    }

    @CommandHandler
    void handle(ChangeTransferStatus cmd) {
        if (!status.canMoveTo(cmd.status())) {
            throw reject(INVALID_TRANSITION);
        }
        apply(new TransferStatusChanged(id, cmd.status()));
    }

    @EventSourcingHandler
    void on(TransferCreated event) {
        id = event.id();
        beneficiaryId = event.beneficiaryId();
        sourceRib = event.sourceRib();
        amount = event.amount();
        description = event.description();
        createdAt = event.createdAt();
        type = event.type();
        status = event.status();
    }

    @EventSourcingHandler
    void on(TransferStatusChanged event) {
        status = event.status();
    }

    private boolean hasSufficientBalance(String rib, BigDecimal amountToDebit) {
        // Solde fixe d'un compte fictif. Aucun débit réel ou réservation.
        BigDecimal balance = switch (rib) {
            case "000000000000000000000010" -> new BigDecimal("1000.00");
            case "000000000000000000000011" -> new BigDecimal("100.00");
            default -> BigDecimal.ZERO;
        };
        return balance.compareTo(amountToDebit) >= 0;
    }

    private static CommandExecutionException reject(String code) {
        return new CommandExecutionException(code, null, code);
    }
}
