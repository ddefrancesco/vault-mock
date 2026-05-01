package org.obiwan.cops;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;

import org.junit.jupiter.api.Test;

import io.quarkus.grpc.GrpcClient;
import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class HelloGrpcServiceTest {
    @GrpcClient
    HelloGrpc helloGrpc;

    @Test
    void testHello() {
        HelloReply reply = helloGrpc
                .sayHello(HelloRequest.newBuilder().setName("Neo").build()).await().atMost(Duration.ofSeconds(5));
        assertEquals("Hello Neo!", reply.getMessage());
    }

    @Test
    void testGenerate() {
        GenerateResponse response = helloGrpc
                .generate(GenerateRequest.newBuilder()
                        .setType("symmetric")
                        .putParameters("algorithm", "AES")
                        .putParameters("keySize", "256")
                        .putParameters("format", "BASE64")
                        .build())
                .await().atMost(Duration.ofSeconds(5));

        assertNotNull(response.getMetadata());
        assertEquals("1.0", response.getMetadata().getVersion());
        assertTrue(response.getMetadata().getTtlSeconds() > 0);
        assertNotNull(response.getMetadata().getId());
        
        assertTrue(response.getDataMap().containsKey("key_id"));
        assertTrue(response.getDataMap().containsKey("key"));
        assertTrue(response.getDataMap().containsKey("algorithm"));
        assertEquals("AES", response.getDataMap().get("algorithm"));
        assertEquals("256", response.getDataMap().get("key_size"));
    }

    @Test
    void testEncrypt() {
        // First generate a key
        GenerateResponse genResponse = helloGrpc
                .generate(GenerateRequest.newBuilder()
                        .setType("symmetric")
                        .putParameters("algorithm", "AES")
                        .putParameters("keySize", "256")
                        .putParameters("format", "BASE64")
                        .build())
                .await().atMost(Duration.ofSeconds(5));

        assertNotNull(genResponse.getMetadata());
        String keyId = genResponse.getMetadata().getId();
        assertTrue(genResponse.getDataMap().containsKey("key"));

        // Then encrypt with that key
        EncryptResponse encResponse = helloGrpc
                .encrypt(EncryptRequest.newBuilder()
                        .setKeyId(keyId)
                        .setPlaintext("My secret message")
                        .build())
                .await().atMost(Duration.ofSeconds(5));

        assertEquals(keyId, encResponse.getKeyId());
        assertEquals("SUCCESS", encResponse.getStatus());
        assertNotNull(encResponse.getCiphertext());
        assertTrue(encResponse.getCiphertext().length() > 0);
    }

    @Test
    void testStore() {
        StoreResponse response = helloGrpc
                .store(StoreRequest.newBuilder()
                        .setSecretId("secret-1")
                        .setSecretData("stored-data")
                        .setMetadata("important-secret")
                        .build())
                .await().atMost(Duration.ofSeconds(5));

        assertEquals("secret-1", response.getSecretId());
        assertEquals("SUCCESS", response.getStatus());
        assertTrue(response.getTimestamp() > 0);
    }

    @Test
    void testEncryptWithInvalidKey() {
        EncryptResponse response = helloGrpc
                .encrypt(EncryptRequest.newBuilder()
                        .setKeyId("non-existent-key")
                        .setPlaintext("test")
                        .build())
                .await().atMost(Duration.ofSeconds(5));

        assertEquals("non-existent-key", response.getKeyId());
        assertTrue(response.getStatus().contains("ERROR"));
    }

}
