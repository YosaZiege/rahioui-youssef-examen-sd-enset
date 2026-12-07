package ma.enset.bank.beneficiary.query;

import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/beneficiaries")
public class BeneficiaryQueryController {
    private final BeneficiaryRepository repository;

    public BeneficiaryQueryController(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public List<BeneficiaryView> list() {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<BeneficiaryView> find(@PathVariable UUID id) {
        return ResponseEntity.of(repository.findById(id));
    }
}
