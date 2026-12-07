package ma.enset.bank.transfer.query;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/transfers")
public class TransferQueryController {
    private final TransferRepository repository;

    public TransferQueryController(TransferRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<TransferView> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<TransferView> find(@PathVariable UUID id) {
        return ResponseEntity.of(repository.findById(id));
    }
}
