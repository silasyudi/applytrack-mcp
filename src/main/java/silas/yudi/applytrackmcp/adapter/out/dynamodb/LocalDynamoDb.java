package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.ResourceInUseException;

import java.net.URI;

/**
 * DynamoDB Local, no contêiner do compose.yaml.
 */
public class LocalDynamoDb implements DynamoDbEnvironment {

    private final LocalProperties properties;

    public LocalDynamoDb(LocalProperties properties) {
        this.properties = properties;
    }

    // O DynamoDB Local exige região e credenciais, mas aceita qualquer valor
    @Override
    public DynamoDbClient createClient() {
        return DynamoDbClient.builder()
                .endpointOverride(URI.create(properties.endpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("local", "local")))
                .build();
    }

    @Override
    public void prepareTable(DynamoDbTable<?> table) {
        try {
            table.createTable();
        } catch (ResourceInUseException e) {
            // A tabela já existe
        }
    }

    @Override
    public String unavailableMessage() {
        return ("Banco de dados indisponível em %s. Confira se o Docker está aberto e se o contêiner do DynamoDB "
                + "está rodando (docker compose up -d na pasta do compose.yaml)").formatted(properties.endpoint());
    }
}
