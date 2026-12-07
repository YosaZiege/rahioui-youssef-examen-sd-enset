package ma.enset.bank.beneficiary.command;

import java.net.URI;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.enset.bank.beneficiary.domain.BeneficiaryAggregate;
import ma.enset.bank.beneficiary.domain.CreateBeneficiary;
import ma.enset.bank.beneficiary.domain.PersonType;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryCommandController {
    private final CommandGateway commands;

    public BeneficiaryCommandController(CommandGateway commands) {
        this.commands = commands;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<Accepted>> create(@RequestBody CreateRequest request) {
        UUID id = UUID.randomUUID();
        return commands.send(new CreateBeneficiary(id, request.lastName(), request.firstName(),
                request.rib(), request.personType())).thenApply(ignored -> ResponseEntity.accepted()
                        .location(URI.create("/api/beneficiaries/" + id)).body(new Accepted(id)));
    }

    @ExceptionHandler(CommandExecutionException.class)
    ProblemDetail handleCommandError(CommandExecutionException exception) {
        return switch (exception.<String>getDetails().orElse("")) {
            case BeneficiaryAggregate.INVALID_RIB ->
                ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le RIB de test doit contenir 24 chiffres et ne peut pas être composé uniquement de zéros.");
            case BeneficiaryAggregate.INVALID_BENEFICIARY ->
                ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Le nom, le prénom et le type de personne sont obligatoires.");
            default -> ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Le service n'a pas pu enregistrer le bénéficiaire.");
        };
    }

    public record CreateRequest(String lastName, String firstName, String rib, PersonType personType) {}

    public record Accepted(UUID id) {}
}
