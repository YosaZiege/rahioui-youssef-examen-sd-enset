package ma.enset.bank.beneficiary.query;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BeneficiaryRepository extends JpaRepository<BeneficiaryView, UUID> {}
