package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

/**
 * O que muda entre o DynamoDB Local e o da AWS. O repositório usa esta interface sem saber qual dos dois está ativo.
 */
public interface DynamoDbEnvironment {

    DynamoDbClient createClient();

    /** Chamado antes da primeira operação, e de novo na seguinte se falhar. */
    void prepareTable(DynamoDbTable<?> table);

    /** O que o usuário deve fazer quando o banco não responde. */
    String unavailableMessage();
}
