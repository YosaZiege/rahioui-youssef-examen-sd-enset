package ma.enset.bank.transfer.query;

import ma.enset.bank.transfer.domain.TransferCreated;
import ma.enset.bank.transfer.domain.TransferStatusChanged;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("transfer-projection")
public class TransferProjection {
    private final TransferRepository repository;

    public TransferProjection(TransferRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    void on(TransferCreated event) {
        repository.save(new TransferView(event));
    }

    @EventHandler
    void on(TransferStatusChanged event) {
        TransferView view = repository.findById(event.id()).orElseThrow();
        view.setStatus(event.status());
        repository.save(view);
    }
}
