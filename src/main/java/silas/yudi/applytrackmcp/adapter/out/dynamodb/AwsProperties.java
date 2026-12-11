package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param profile perfil da AWS CLI; nulo ou em branco usa as credenciais do ambiente
 */
@ConfigurationProperties("applytrack.dynamodb")
public record AwsProperties(String region, String profile) {
}
