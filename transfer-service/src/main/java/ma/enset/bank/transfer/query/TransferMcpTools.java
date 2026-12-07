package ma.enset.bank.transfer.query;

import java.util.UUID;
import ma.enset.bank.transfer.domain.TransferStatus;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class TransferMcpTools {
    @Bean
    ToolCallbackProvider transferToolCallbacks(TransferRepository repository) {
        return MethodToolCallbackProvider.builder().toolObjects(new Lookup(repository)).build();
    }

    public static class Lookup {
        private final TransferRepository repository;

        Lookup(TransferRepository repository) {
            this.repository = repository;
        }

        @Tool(name = "getTransferStatus", description = "Consulte l'état d'un virement par identifiant.")
        public TransferResult getTransferStatus(@ToolParam(description = "L'identifiant UUID du virement") UUID id) {
            return repository.findById(id)
                    .map(view -> new TransferResult(true, view.getId(), view.getStatus()))
                    .orElseGet(() -> new TransferResult(false, id, null));
        }
    }

    public record TransferResult(boolean found, UUID id, TransferStatus status) {}
}
