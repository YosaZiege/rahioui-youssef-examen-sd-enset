package ma.enset.bank.beneficiary.query;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import java.util.UUID;
import ma.enset.bank.beneficiary.domain.BeneficiaryCreated;
import ma.enset.bank.beneficiary.domain.PersonType;

@Entity
public class BeneficiaryView {
    @Id
    private UUID id;
    private String lastName;
    private String firstName;
    private String rib;
    @Enumerated(EnumType.STRING)
    private PersonType personType;

    protected BeneficiaryView() {}

    BeneficiaryView(BeneficiaryCreated event) {
        id = event.id();
        lastName = event.lastName();
        firstName = event.firstName();
        rib = event.rib();
        personType = event.personType();
    }

    public UUID getId() { return id; }
    public String getLastName() { return lastName; }
    public String getFirstName() { return firstName; }
    public String getRib() { return rib; }
    public PersonType getPersonType() { return personType; }
}
