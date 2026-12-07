package ma.enset.bank.beneficiary.query;

import ma.enset.bank.beneficiary.domain.BeneficiaryCreated;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("beneficiary-projection")
public class BeneficiaryProjection {
    private final BeneficiaryRepository repository;

    public BeneficiaryProjection(BeneficiaryRepository repository) {
        this.repository = repository;
    }

    @EventHandler
    void on(BeneficiaryCreated event) {
        repository.save(new BeneficiaryView(event));
    }
}
