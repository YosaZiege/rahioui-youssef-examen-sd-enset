package ma.enset.bank.transfer.command;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import ma.enset.bank.transfer.domain.ChangeTransferStatus;
import ma.enset.bank.transfer.domain.CreateTransfer;
import ma.enset.bank.transfer.domain.TransferAggregate;
import ma.enset.bank.transfer.domain.TransferStatus;
import ma.enset.bank.transfer.domain.TransferType;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.modelling.command.AggregateNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfers")
public class TransferCommandController {
    private final CommandGateway commands;

    public TransferCommandController(CommandGateway commands) {
        this.commands = commands;
    }

    @PostMapping
    public CompletableFuture<ResponseEntity<Accepted>> create(@RequestBody CreateRequest request) {
        UUID id = UUID.randomUUID();
        return commands.send(new CreateTransfer(id, request.beneficiaryId(), request.sourceRib(),
                request.amount(), request.description(), Instant.now(), request.type())).thenApply(ignored -> accepted(id));
    }

    @PostMapping("/{id}/status")
    public CompletableFuture<ResponseEntity<Accepted>> changeStatus(@PathVariable UUID id,
            @RequestBody StatusRequest request) {
        return commands.send(new ChangeTransferStatus(id, request.status())).thenApply(ignored -> accepted(id));
    }

    @ExceptionHandler(AggregateNotFoundException.class)
    ProblemDetail handleNotFound() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, "Virement introuvable.");
    }

    @ExceptionHandler(CommandExecutionException.class)
    ProblemDetail handleCommandError(CommandExecutionException exception) {
        return switch (exception.<String>getDetails().orElse("")) {
            case TransferAggregate.INVALID_TRANSFER -> ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    "Vérifier le bénéficiaire, le RIB source, le type et la longueur de la description.");
            case TransferAggregate.INVALID_AMOUNT -> ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
                    "Le montant doit être strictement supérieur à 100 DH, au centime près.");
            case TransferAggregate.INSUFFICIENT_BALANCE -> ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_ENTITY,
                    "Solde simulé insuffisant.");
            case TransferAggregate.INVALID_TRANSITION -> ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT,
                    "Seul un virement PENDING peut passer à EXECUTED, REJECTED ou CANCELED.");
            default -> ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
                    "La commande de virement n'a pas abouti.");
        };
    }

    private ResponseEntity<Accepted> accepted(UUID id) {
        return ResponseEntity.accepted().location(URI.create("/api/transfers/" + id)).body(new Accepted(id));
    }

    public record CreateRequest(UUID beneficiaryId, String sourceRib, BigDecimal amount, String description,
                                TransferType type) {}
    public record StatusRequest(TransferStatus status) {}
    public record Accepted(UUID id) {}
}
