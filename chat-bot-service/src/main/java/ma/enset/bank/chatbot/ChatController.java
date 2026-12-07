package ma.enset.bank.chatbot;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.mcp.SyncMcpToolCallbackProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/chat")
public class ChatController {
    private static final String BENEFICIARY = "getBeneficiary";
    private static final String TRANSFER = "getTransferStatus";
    private static final Set<String> ALLOWED_TOOLS = Set.of(BENEFICIARY, TRANSFER);
    private static final Pattern UUID = Pattern.compile(
            "\\b[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}\\b", Pattern.CASE_INSENSITIVE);
    private static final String INSTRUCTIONS = """
            Tu es l'assistant d'un POC bancaire en lecture seule. Consulte les outils MCP pour
            toute donnée métier. Demande l'identifiant UUID s'il manque. Dis clairement si
            l'outil ne trouve rien. Ne prétends jamais modifier un compte ni exécuter un virement.
            N'invente aucune donnée et réponds dans la langue de l'utilisateur.
            """;

    private final List<McpSyncClient> clients;
    private final ChatClient chatClient;
    private final ObjectMapper mapper;

    public ChatController(List<McpSyncClient> clients, ObjectProvider<ChatModel> model, ObjectMapper mapper) {
        this.clients = clients;
        ChatModel available = model.getIfAvailable();
        this.chatClient = available == null ? null : ChatClient.create(available);
        this.mapper = mapper;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request) {
        String message = request.message();
        if (message == null || message.isBlank() || message.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message requis (1 à 1 000 caractères).");
        }
        if (chatClient == null) {
            return new ChatResponse(localAnswer(message), "mcp-demo");
        }
        var tools = new SyncMcpToolCallbackProvider((client, tool) -> ALLOWED_TOOLS.contains(tool.name()), clients);
        String answer = chatClient.prompt().system(INSTRUCTIONS).user(message)
                .toolCallbacks(tools.getToolCallbacks()).call().content();
        return new ChatResponse(answer, "openai");
    }

    private String localAnswer(String message) {
        String text = Normalizer.normalize(message, Normalizer.Form.NFD).replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT);
        String tool = text.contains("virement") || text.contains("transfer") ? TRANSFER
                : text.contains("beneficiaire") || text.contains("beneficiary") ? BENEFICIARY : null;
        var id = UUID.matcher(message);
        if (tool == null || !id.find()) {
            return "Indiquez « bénéficiaire » ou « état du virement » suivi de son identifiant UUID.";
        }
        try {
            McpSyncClient client = clients.stream().filter(candidate -> candidate.listTools().tools().stream()
                    .anyMatch(available -> tool.equals(available.name()))).findFirst().orElseThrow();
            var result = client.callTool(new CallToolRequest(tool, Map.of("id", id.group())));
            if (Boolean.TRUE.equals(result.isError())) {
                throw new IllegalStateException("MCP tool call failed");
            }
            String json = result.content().stream().filter(TextContent.class::isInstance)
                    .map(TextContent.class::cast).findFirst().orElseThrow().text();
            JsonNode data = mapper.readTree(json);
            if (!data.path("found").asBoolean()) {
                return TRANSFER.equals(tool) ? "Virement introuvable." : "Bénéficiaire introuvable.";
            }
            return TRANSFER.equals(tool) ? "État du virement : " + data.path("status").asText() + "."
                    : "Bénéficiaire : " + data.path("firstName").asText() + " " + data.path("lastName").asText()
                       + " (" + data.path("personType").asText() + ").";
        } catch (JsonProcessingException | RuntimeException failure) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Lecture MCP indisponible.", failure);
        }
    }

    public record ChatRequest(String message) {}
    public record ChatResponse(String answer, String mode) {}
}
