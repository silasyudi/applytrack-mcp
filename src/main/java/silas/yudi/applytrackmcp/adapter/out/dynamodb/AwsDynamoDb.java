package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import software.amazon.awssdk.auth.credentials.ProfileCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.profiles.ProfileFile;
import software.amazon.awssdk.profiles.ProfileProperty;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * DynamoDB da AWS, com a infraestrutura criada pelo Terraform (infra/).
 */
public class AwsDynamoDb implements DynamoDbEnvironment {

    private final AwsProperties properties;

    public AwsDynamoDb(AwsProperties properties) {
        this.properties = properties;
    }

    @Override
    public DynamoDbClient createClient() {
        var builder = DynamoDbClient.builder().region(Region.of(properties.region()));

        if (hasProfile()) {
            builder.credentialsProvider(ProfileCredentialsProvider.create(properties.profile()));
        }

        return builder.build();
    }

    @Override
    public void prepareTable(DynamoDbTable<?> table) {
        // A tabela é criada pelo Terraform
    }

    // O login expirado é a causa mais comum, e o SDK o informa com a mesma exceção da falta de conexão
    @Override
    public String unavailableMessage() {
        var renewal = hasProfile()
                ? "renove o login do perfil %1$s (por exemplo, aws login --profile %1$s)".formatted(loginProfile())
                : "renove as credenciais";
        return "Banco de dados da AWS indisponível. O login da AWS pode ter expirado: " + renewal
                + " e tente de novo, sem reiniciar o servidor. Se continuar, confira a conexão com a internet";
    }

    private boolean hasProfile() {
        return properties.profile() != null && !properties.profile().isBlank();
    }

    /** Um perfil que assume um papel não tem login próprio: quem faz login é o perfil de origem. */
    private String loginProfile() {
        return ProfileFile.defaultProfileFile()
                .profile(properties.profile())
                .flatMap(found -> found.property(ProfileProperty.SOURCE_PROFILE))
                .orElse(properties.profile());
    }
}
