package silas.yudi.applytrackmcp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.AwsDynamoDb;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.AwsProperties;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.DynamoDbEnvironment;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.DynamoDbJobApplicationRepository;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.JobApplicationItem;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.LocalDynamoDb;
import silas.yudi.applytrackmcp.adapter.out.dynamodb.LocalProperties;
import silas.yudi.applytrackmcp.application.port.out.JobApplicationRepository;
import silas.yudi.applytrackmcp.config.DynamoDbConfig.TableProperties;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * Escolhe o banco pelo perfil do Spring: o da AWS com o perfil aws, o local sem ele.
 */
@Configuration
@EnableConfigurationProperties({TableProperties.class, LocalProperties.class, AwsProperties.class})
public class DynamoDbConfig {

    /** O que vale para os dois bancos. */
    @ConfigurationProperties("applytrack.dynamodb")
    public record TableProperties(String tableName) {
    }

    @Bean
    @Profile("!aws")
    DynamoDbEnvironment localDynamoDb(LocalProperties properties) {
        return new LocalDynamoDb(properties);
    }

    @Bean
    @Profile("aws")
    DynamoDbEnvironment awsDynamoDb(AwsProperties properties) {
        return new AwsDynamoDb(properties);
    }

    @Bean
    DynamoDbClient dynamoDbClient(DynamoDbEnvironment environment) {
        return environment.createClient();
    }

    @Bean
    JobApplicationRepository jobApplicationRepository(DynamoDbClient client, DynamoDbEnvironment environment,
                                                      TableProperties properties) {
        var table = DynamoDbEnhancedClient.builder()
                .dynamoDbClient(client)
                .build()
                .table(properties.tableName(), TableSchema.fromBean(JobApplicationItem.class));
        return new DynamoDbJobApplicationRepository(table, environment);
    }
}
