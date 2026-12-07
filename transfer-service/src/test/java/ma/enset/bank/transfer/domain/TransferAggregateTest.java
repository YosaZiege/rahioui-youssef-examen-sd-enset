package ma.enset.bank.transfer.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

class TransferAggregateTest {
    private static final UUID ID = UUID.fromString("08331763-30ee-4c36-b30b-93b671f18006");
    private static final UUID BENEFICIARY = UUID.fromString("f5db1bbb-3895-49f0-a050-736266260707");
    private static final Instant DATE = Instant.parse("2026-12-07T09:00:00Z");
    private static final String SOURCE = "000000000000000000000010";
    private static final String DESCRIPTION = "Test";
    private final AggregateTestFixture<TransferAggregate> fixture = new AggregateTestFixture<>(TransferAggregate.class);

    @ParameterizedTest
    @ValueSource(strings = {"100.01", "1000.00"})
    void acceptsAmountAboveMinimumAndUpToAvailableBalance(String amount) {
        fixture.givenNoPriorActivity().when(create(SOURCE, amount))
                .expectSuccessfulHandlerExecution().expectEvents(created(amount));
    }

    @ParameterizedTest
    @CsvSource({"000000000000000000000010,100.00,INVALID_AMOUNT",
                "000000000000000000000010,100.001,INVALID_AMOUNT",
                "000000000000000000000010,1000.01,INSUFFICIENT_BALANCE",
                "000000000000000000000011,100.01,INSUFFICIENT_BALANCE"})
    void rejectsInvalidAmountsOrInsufficientBalance(String rib, String amount, String error) {
        fixture.givenNoPriorActivity().when(create(rib, amount))
                .expectException(CommandExecutionException.class).expectExceptionDetails(error).expectNoEvents();
    }

    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = {"EXECUTED", "REJECTED", "CANCELED"})
    void allowsPendingToTransitionToEachTerminalStatus(TransferStatus status) {
        fixture.given(created("100.01")).when(new ChangeTransferStatus(ID, status))
                .expectEvents(new TransferStatusChanged(ID, status));
    }

    @ParameterizedTest
    @EnumSource(value = TransferStatus.class, names = {"EXECUTED", "REJECTED", "CANCELED"})
    void rejectsAnotherTransitionAfterReplayingTerminalStatus(TransferStatus terminal) {
        TransferStatus next = terminal == TransferStatus.CANCELED ? TransferStatus.EXECUTED : TransferStatus.CANCELED;
        fixture.given(created("100.01"), new TransferStatusChanged(ID, terminal))
                .when(new ChangeTransferStatus(ID, next))
                .expectException(CommandExecutionException.class).expectExceptionDetails(TransferAggregate.INVALID_TRANSITION)
                .expectNoEvents();
    }

    @Test
    void rejectsTransitionFromPendingToPending() {
        fixture.given(created("100.01")).when(new ChangeTransferStatus(ID, TransferStatus.PENDING))
                .expectException(CommandExecutionException.class).expectExceptionDetails(TransferAggregate.INVALID_TRANSITION)
                .expectNoEvents();
    }

    private CreateTransfer create(String rib, String amount) {
        return new CreateTransfer(ID, BENEFICIARY, rib, new BigDecimal(amount), DESCRIPTION, DATE, TransferType.NORMAL);
    }

    private TransferCreated created(String amount) {
        return new TransferCreated(ID, BENEFICIARY, SOURCE, new BigDecimal(amount), DESCRIPTION,
                DATE, TransferType.NORMAL, TransferStatus.PENDING);
    }
}
