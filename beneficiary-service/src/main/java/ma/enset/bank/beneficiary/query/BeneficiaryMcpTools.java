package ma.enset.bank.beneficiary.query;

import java.util.UUID;
import ma.enset.bank.beneficiary.domain.PersonType;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class BeneficiaryMcpTools {
    @Bean
    ToolCallbackProvider beneficiaryToolCallbacks(BeneficiaryRepository repository) {
        return MethodToolCallbackProvider.builder().toolObjects(new Lookup(repository)).build();
    }

    public static class Lookup {
        private final BeneficiaryRepository repository;

        Lookup(BeneficiaryRepository repository) {
            this.repository = repository;
        }

        @Tool(name = "getBeneficiary", description = "Recherche un bénéficiaire par identifiant, sans exposer son RIB.")
        public BeneficiaryResult getBeneficiary(@ToolParam(description = "L'identifiant UUID du bénéficiaire") UUID id) {
            return repository.findById(id)
                    .map(view -> new BeneficiaryResult(true, view.getId(), view.getFirstName(), view.getLastName(),
                            view.getPersonType()))
                    .orElseGet(() -> new BeneficiaryResult(false, id, null, null, null));
        }
    }

    public record BeneficiaryResult(boolean found, UUID id, String firstName, String lastName, PersonType personType) {}
}
