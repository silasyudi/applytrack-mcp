package silas.yudi.applytrackmcp.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class DynamoDbConfigTest {

    // O perfil aparece na mensagem de login expirado: precisa ser aquele em que o usuário faz login
    @Nested
    class LoginProfile {

        private static final String CONFIG_FILE = "aws.configFile";
        private static final String CREDENTIALS_FILE = "aws.sharedCredentialsFile";

        private String previousConfigFile;
        private String previousCredentialsFile;

        // Nunca os arquivos de verdade da máquina (~/.aws)
        @BeforeEach
        void useTemporaryAwsFiles(@TempDir Path directory) throws IOException {
            var config = Files.writeString(directory.resolve("config"), """
                    [profile admin]
                    region = us-east-2

                    [profile server]
                    role_arn = arn:aws:iam::123456789012:role/server
                    source_profile = admin
                    """);
            var credentials = Files.createFile(directory.resolve("credentials"));

            previousConfigFile = System.setProperty(CONFIG_FILE, config.toString());
            previousCredentialsFile = System.setProperty(CREDENTIALS_FILE, credentials.toString());
        }

        @AfterEach
        void restoreAwsFiles() {
            restore(CONFIG_FILE, previousConfigFile);
            restore(CREDENTIALS_FILE, previousCredentialsFile);
        }

        @Test
        void profileThatAssumesARoleUsesTheSourceProfile() {
            assertThat(DynamoDbConfig.loginProfile("server")).isEqualTo("admin");
        }

        @Test
        void profileWithoutSourceProfileUsesItself() {
            assertThat(DynamoDbConfig.loginProfile("admin")).isEqualTo("admin");
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = {"", "   "})
        void withoutProfileThereIsNoLoginProfile(String profile) {
            assertThat(DynamoDbConfig.loginProfile(profile)).isNull();
        }

        private static void restore(String property, String previous) {
            if (previous == null) {
                System.clearProperty(property);
            } else {
                System.setProperty(property, previous);
            }
        }
    }
}
