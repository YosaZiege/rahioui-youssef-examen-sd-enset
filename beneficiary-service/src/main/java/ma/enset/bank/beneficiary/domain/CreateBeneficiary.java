package ma.enset.bank.beneficiary.domain;

import java.util.UUID;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record CreateBeneficiary(@TargetAggregateIdentifier UUID id, String lastName,
                                String firstName, String rib, PersonType personType) {}
