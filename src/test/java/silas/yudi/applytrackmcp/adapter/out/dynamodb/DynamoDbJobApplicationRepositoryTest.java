package silas.yudi.applytrackmcp.adapter.out.dynamodb;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import silas.yudi.applytrackmcp.application.port.out.StorageUnavailableException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Key;

import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Só a conversa com o {@link DynamoDbEnvironment}; a leitura e a gravação estão no
 * {@link DynamoDbJobApplicationRepositoryIT}.
 */
class DynamoDbJobApplicationRepositoryTest {

    private final DynamoDbTable<JobApplicationItem> table = mock();
    private final DynamoDbEnvironment environment = mock();
    private final DynamoDbJobApplicationRepository repository = new DynamoDbJobApplicationRepository(table, environment);

    @Nested
    class TablePreparation {

        // O servidor sobe mesmo com o banco fora
        @Test
        void doesNotPrepareTheTableBeforeTheFirstUse() {
            verifyNoInteractions(environment, table);
        }

        @Test
        void preparesTheTableOnceAndBeforeTheFirstOperation() {
            repository.deleteById("id-1");
            repository.deleteById("id-2");

            var order = inOrder(environment, table);
            order.verify(environment).prepareTable(table);
            order.verify(table, times(2)).deleteItem(any(Key.class));
            // O inOrder não percebe uma segunda preparação entre as duas operações
            verify(environment, times(1)).prepareTable(table);
        }

        @Test
        void triesAgainOnTheNextOperationWhenItFails() {
            when(environment.unavailableMessage()).thenReturn("Banco fora");
            doThrow(SdkClientException.create("connection refused")).doNothing().when(environment).prepareTable(table);

            assertThatExceptionOfType(StorageUnavailableException.class)
                    .isThrownBy(() -> repository.deleteById("id-1"));
            verify(table, never()).deleteItem(any(Key.class));

            repository.deleteById("id-1");

            verify(environment, times(2)).prepareTable(table);
            verify(table).deleteItem(Key.builder().partitionValue("id-1").build());
        }
    }

    @Nested
    class UnavailableDatabase {

        private final SdkClientException failure = SdkClientException.create("connection refused");

        @Test
        void explainsWithTheMessageOfTheEnvironmentAndKeepsTheCause() {
            doNothing().when(environment).prepareTable(table);
            when(environment.unavailableMessage()).thenReturn("Banco fora");
            when(table.deleteItem(any(Key.class))).thenThrow(failure);

            assertThatExceptionOfType(StorageUnavailableException.class)
                    .isThrownBy(() -> repository.deleteById("id-1"))
                    .withMessage("Banco fora")
                    .havingCause().isSameAs(failure);
        }
    }
}
