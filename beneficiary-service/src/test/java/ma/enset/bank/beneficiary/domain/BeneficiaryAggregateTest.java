package ma.enset.bank.beneficiary.domain;

import java.util.UUID;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;

class BeneficiaryAggregateTest {
    private static final UUID ID = UUID.fromString("f5db1bbb-3895-49f0-a050-736266260707");
    private static final String RIB = "000000000000000000000001";
    private final AggregateTestFixture<BeneficiaryAggregate> fixture =
            new AggregateTestFixture<>(BeneficiaryAggregate.class);

    @Test
    void emitsCreationForValidRib() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiary(ID, " Test ", "Sara", RIB, PersonType.PHYSIQUE))
                .expectSuccessfulHandlerExecution()
                .expectEvents(new BeneficiaryCreated(ID, "Test", "Sara", RIB, PersonType.PHYSIQUE));
    }

    @Test
    void rejectsShortRibWithoutEmittingEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiary(ID, "Test", "Sara", "12345", PersonType.PHYSIQUE))
                .expectException(CommandExecutionException.class)
                .expectExceptionDetails(BeneficiaryAggregate.INVALID_RIB)
                .expectNoEvents();
    }

    @Test
    void rejectsAnAllZeroRibWithoutEmittingEvent() {
        fixture.givenNoPriorActivity()
                .when(new CreateBeneficiary(ID, "Test", "Sara", "0".repeat(24), PersonType.PHYSIQUE))
                .expectException(CommandExecutionException.class)
                .expectExceptionDetails(BeneficiaryAggregate.INVALID_RIB)
                .expectNoEvents();
    }
}
