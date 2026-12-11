package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class LocalDynamoDbTest {

    private final LocalDynamoDb local = new LocalDynamoDb(new LocalProperties("http://localhost:1234"));

    @Nested
    class CreateClient {

        @Test
        void connectsToTheEndpoint() {
            try (var client = local.createClient()) {
                assertThat(client.serviceClientConfiguration().endpointOverride())
                        .contains(URI.create("http://localhost:1234"));
            }
        }

        // O DynamoDB Local aceita qualquer credencial: as da AWS nunca podem ir para ele
        @Test
        void usesFakeCredentials() {
            try (var client = local.createClient()) {
                var credentials = client.serviceClientConfiguration().credentialsProvider().resolveIdentity().join();

                assertThat(credentials.accessKeyId()).isEqualTo("local");
                assertThat(credentials.secretAccessKey()).isEqualTo("local");
            }
        }
    }

    // A criação de verdade, no DynamoDB Local, está no DynamoDbJobApplicationRepositoryIT
    @Nested
    class PrepareTable {

        private final DynamoDbTable<?> table = mock();

        @Test
        void createsTheTable() {
            local.prepareTable(table);

            verify(table).createTable();
        }

        @Test
        void acceptsATableThatAlreadyExists() {
            doThrow(ResourceInUseException.builder().build()).when(table).createTable();

            assertThatCode(() -> local.prepareTable(table)).doesNotThrowAnyException();
        }

        // O repositório precisa saber que falhou, para explicar e tentar de novo
        @Test
        void doesNotHideOtherFailures() {
            var failure = SdkClientException.create("connection refused");
            doThrow(failure).when(table).createTable();

            assertThatThrownBy(() -> local.prepareTable(table)).isSameAs(failure);
        }
    }

    @Nested
    class UnavailableMessage {

        @Test
        void explainsHowToStartTheDatabase() {
            assertThat(local.unavailableMessage()).isEqualTo("Banco de dados indisponível em http://localhost:1234. "
                    + "Confira se o Docker está aberto e se o contêiner do DynamoDB está rodando "
                    + "(docker compose up -d na pasta do compose.yaml)");
        }
    }
}
