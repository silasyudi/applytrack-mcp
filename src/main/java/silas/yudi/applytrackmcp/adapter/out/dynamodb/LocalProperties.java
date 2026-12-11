package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("applytrack.dynamodb")
public record LocalProperties(String endpoint) {
}
