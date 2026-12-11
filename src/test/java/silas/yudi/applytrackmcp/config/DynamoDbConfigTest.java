package silas.yudi.applytrackmcp.config;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.AwsDynamoDb;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.DynamoDbEnvironment;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.LocalDynamoDb;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Usa os application*.yaml de verdade: confere a escolha do banco e os valores que chegam a ele.
 */
class DynamoDbConfigTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withInitializer(new ConfigDataApplicationContextInitializer())
            // Nunca os arquivos de verdade da máquina (~/.aws)
            .withSystemProperties("aws.configFile=target/no-aws-config", "aws.sharedCredentialsFile=target/no-aws-credentials")
            .withUserConfiguration(DynamoDbConfig.class);

    @Nested
    class WithoutProfile {

        @Test
        void usesTheLocalDatabase() {
            context.run(started -> {
                assertThat(started.getBean(DynamoDbEnvironment.class)).isExactlyInstanceOf(LocalDynamoDb.class);
                assertThat(started.getBean(DynamoDbClient.class).serviceClientConfiguration().endpointOverride())
                        .contains(URI.create("http://localhost:8000"));
            });
        }
    }

    @Nested
    class AwsProfile {

        @Test
        void usesTheAwsDatabase() {
            context.withPropertyValues("spring.profiles.active=aws").run(started -> {
                assertThat(started.getBean(DynamoDbEnvironment.class)).isExactlyInstanceOf(AwsDynamoDb.class);

                var client = started.getBean(DynamoDbClient.class).serviceClientConfiguration();
                assertThat(client.region()).isEqualTo(Region.US_EAST_2);
                assertThat(client.endpointOverride()).isEmpty();
            });
        }

        @Test
        void usesTheServerCredentialsProfile() {
            context.withPropertyValues("spring.profiles.active=aws").run(started ->
                    assertThat(started.getBean(DynamoDbEnvironment.class).unavailableMessage())
                            .isEqualTo("Banco de dados da AWS indisponível. O login da AWS pode ter expirado: renove o "
                                    + "login do perfil applytrack-server (por exemplo, aws login --profile "
                                    + "applytrack-server) e tente de novo, sem reiniciar o servidor. Se continuar, "
                                    + "confira a conexão com a internet"));
        }
    }
}
