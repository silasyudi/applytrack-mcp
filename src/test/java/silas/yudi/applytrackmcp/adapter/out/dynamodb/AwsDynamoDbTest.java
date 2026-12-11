package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.regions.Region;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

class AwsDynamoDbTest {

    private final Map<String, String> previousProperties = new HashMap<>();

    // Nunca os arquivos de verdade da máquina (~/.aws)
    @BeforeEach
    void useTemporaryAwsFiles(@TempDir Path directory) throws IOException {
        var config = Files.writeString(directory.resolve("config"), """
                [profile admin]
                aws_access_key_id = admin-key
                aws_secret_access_key = admin-secret

                [profile server]
                role_arn = arn:aws:iam::123456789012:role/server
                source_profile = admin
                """);
        var credentials = Files.createFile(directory.resolve("credentials"));

        setProperty("aws.configFile", config.toString());
        setProperty("aws.sharedCredentialsFile", credentials.toString());
    }

    @AfterEach
    void restoreProperties() {
        previousProperties.forEach((name, previous) -> {
            if (previous == null) {
                System.clearProperty(name);
            } else {
                System.setProperty(name, previous);
            }
        });
    }

    @Nested
    class CreateClient {

        @Test
        void connectsToTheRegionWithoutALocalEndpoint() {
            try (var client = aws("admin").createClient()) {
                assertThat(client.serviceClientConfiguration().region()).isEqualTo(Region.US_EAST_2);
                assertThat(client.serviceClientConfiguration().endpointOverride()).isEmpty();
            }
        }

        @Test
        void usesTheCredentialsOfTheProfile() {
            // As do ambiente existem, mas o perfil informado vale mais
            setEnvironmentCredentials();

            assertCredentials("admin", "admin-key", "admin-secret");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void withoutProfileUsesTheCredentialsOfTheEnvironment(String profile) {
            setEnvironmentCredentials();

            assertCredentials(profile, "environment-key", "environment-secret");
        }

        private void setEnvironmentCredentials() {
            setProperty("aws.accessKeyId", "environment-key");
            setProperty("aws.secretAccessKey", "environment-secret");
        }

        private static void assertCredentials(String profile, String accessKey, String secretKey) {
            try (var client = aws(profile).createClient()) {
                var credentials = client.serviceClientConfiguration().credentialsProvider().resolveIdentity().join();

                assertThat(credentials.accessKeyId()).isEqualTo(accessKey);
                assertThat(credentials.secretAccessKey()).isEqualTo(secretKey);
            }
        }
    }

    @Nested
    class PrepareTable {

        // Quem cria a tabela é o Terraform, e o papel do servidor nem tem permissão para isso
        @Test
        void doesNotTouchTheTable() {
            DynamoDbTable<?> table = mock();

            aws("server").prepareTable(table);

            verifyNoInteractions(table);
        }
    }

    // A mensagem cita o perfil em que o usuário faz login, que pode não ser o do servidor
    @Nested
    class UnavailableMessage {

        private static final String ADMIN_LOGIN = "Banco de dados da AWS indisponível. O login da AWS pode ter "
                + "expirado: renove o login do perfil admin (por exemplo, aws login --profile admin) e tente de novo, "
                + "sem reiniciar o servidor. Se continuar, confira a conexão com a internet";

        @Test
        void profileThatAssumesARoleSuggestsTheSourceProfile() {
            assertThat(aws("server").unavailableMessage()).isEqualTo(ADMIN_LOGIN);
        }

        @Test
        void profileWithoutSourceProfileSuggestsItself() {
            assertThat(aws("admin").unavailableMessage()).isEqualTo(ADMIN_LOGIN);
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void withoutProfileSuggestsRenewingTheCredentials(String profile) {
            assertThat(aws(profile).unavailableMessage()).isEqualTo("Banco de dados da AWS indisponível. O login da "
                    + "AWS pode ter expirado: renove as credenciais e tente de novo, sem reiniciar o servidor. Se "
                    + "continuar, confira a conexão com a internet");
        }
    }

    private static AwsDynamoDb aws(String profile) {
        return new AwsDynamoDb(new AwsProperties("us-east-2", profile));
    }

    private void setProperty(String name, String value) {
        previousProperties.put(name, System.setProperty(name, value));
    }
}
