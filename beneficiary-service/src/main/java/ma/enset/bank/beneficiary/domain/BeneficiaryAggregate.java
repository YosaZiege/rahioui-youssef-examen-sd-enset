package ma.enset.bank.beneficiary.domain;

import java.util.UUID;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class BeneficiaryAggregate {
    public static final String INVALID_RIB = "INVALID_RIB";
    public static final String INVALID_BENEFICIARY = "INVALID_BENEFICIARY";

    @AggregateIdentifier
    private UUID id;
    private String lastName;
    private String firstName;
    private String rib;
    private PersonType personType;

    protected BeneficiaryAggregate() {}

    @CommandHandler
    public BeneficiaryAggregate(CreateBeneficiary command) {
        if (!isRibValid(command.rib())) {
            throw new CommandExecutionException("Invalid RIB", null, INVALID_RIB);
        }
        if (command.lastName() == null || command.lastName().isBlank()
                || command.firstName() == null || command.firstName().isBlank()
                || command.personType() == null) {
            throw new CommandExecutionException("Missing name or person type", null, INVALID_BENEFICIARY);
        }
        AggregateLifecycle.apply(new BeneficiaryCreated(command.id(), command.lastName().trim(),
                command.firstName().trim(), command.rib(), command.personType()));
    }

    @EventSourcingHandler
    void on(BeneficiaryCreated event) {
        id = event.id();
        lastName = event.lastName();
        firstName = event.firstName();
        rib = event.rib();
        personType = event.personType();
    }

    private boolean isRibValid(String rib) {
        // Simulation du service de validation : pas de contrôle bancaire réel.
        return rib != null && rib.matches("[0-9]{24}") && !rib.equals("0".repeat(24));
    }
}
