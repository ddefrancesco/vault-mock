package org.obiwan.cops;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.jboss.logmanager.Logger;

import io.quarkus.grpc.GrpcService;
import io.smallrye.mutiny.Uni;

@GrpcService
public class HelloGrpcService implements HelloGrpc {
    private static Logger logger = Logger.getLogger(HelloGrpcService.class.getName());
    private final Map<String, String> keyStore = new HashMap<>();
    private final Map<String, StoredSecret> secretStore = new HashMap<>();

    @Override
    public Uni<HelloReply> sayHello(HelloRequest request) {
        return Uni.createFrom().item("Hello " + request.getName() + "!")
                .map(msg -> HelloReply.newBuilder().setMessage(msg).build());
    }

    @Override
    public Uni<GenerateResponse> generate(GenerateRequest request) {
        return Uni.createFrom().item(() -> {
            try {
                String type = request.getType();
                Map<String, String> parameters = request.getParametersMap();
                
                // Estrai i parametri dalla mappa
                String algorithm = parameters.getOrDefault("algorithm", "AES");
                int keySize = Integer.parseInt(parameters.getOrDefault("keySize", "256"));
                String format = parameters.getOrDefault("format", "BASE64");
                
                // Genera la chiave
                KeyGenerator keyGen = KeyGenerator.getInstance(algorithm);
                keyGen.init(keySize);
                SecretKey secretKey = keyGen.generateKey();
                String encodedKey = Base64.getEncoder().encodeToString(secretKey.getEncoded());
                
                // Crea un ID univoco per la chiave
                String keyId = "key_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 10000);
                keyStore.put(keyId, encodedKey);
                
                // Costruisci la mappa di dati da ritornare
                Map<String, String> dataMap = new HashMap<>();
                dataMap.put("key_id", keyId);
                dataMap.put("key", encodedKey);
                dataMap.put("algorithm", algorithm);
                dataMap.put("key_size", String.valueOf(keySize));
                dataMap.put("format", format);
                
                // Costruisci la metadata
                long currentTime = System.currentTimeMillis();
                Metadata metadata = Metadata.newBuilder()
                        .setVersion("1.0")
                        .setGeneratedAt(String.valueOf(currentTime))
                        .setTtlSeconds(3600)
                        .setId(keyId)
                        .build();
                
                return GenerateResponse.newBuilder()
                        .putAllData(dataMap)
                        .setMetadata(metadata)
                        .build();
            } catch (Exception e) {
                return GenerateResponse.newBuilder()
                        .putData("error", e.getMessage())
                        .build();
            }
        });
    }

    @Override
    public Uni<EncryptResponse> encrypt(EncryptRequest request) {
        return Uni.createFrom().item(() -> {
            try {
                String keyId = request.getKeyId();
                String plaintext = request.getPlaintext();

                String encodedKey = keyStore.get(keyId);
                if (encodedKey == null) {
                    return EncryptResponse.newBuilder()
                            .setKeyId(keyId)
                            .setStatus("ERROR: Key not found")
                            .build();
                }

                byte[] decodedKey = Base64.getDecoder().decode(encodedKey);
                SecretKey originalKey = new SecretKeySpec(decodedKey, 0, decodedKey.length, "AES");

                Cipher cipher = Cipher.getInstance("AES");
                cipher.init(Cipher.ENCRYPT_MODE, originalKey);

                byte[] encryptedData = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
                String ciphertext = Base64.getEncoder().encodeToString(encryptedData);

                return EncryptResponse.newBuilder()
                        .setKeyId(keyId)
                        .setCiphertext(ciphertext)
                        .setStatus("SUCCESS")
                        .build();
            } catch (Exception e) {
                return EncryptResponse.newBuilder()
                        .setKeyId(request.getKeyId())
                        .setStatus("ERROR: " + e.getMessage())
                        .build();
            }
        });
    }

    @Override
    public Uni<StoreResponse> store(StoreRequest request) {
        return Uni.createFrom().item(() -> {
            try {
                String secretId = request.getSecretId();
                String secretData = request.getSecretData();
                String metadata = request.getMetadata();

                StoredSecret secret = new StoredSecret(secretData, metadata, System.currentTimeMillis());
                secretStore.put(secretId, secret);

                return StoreResponse.newBuilder()
                        .setSecretId(secretId)
                        .setStatus("SUCCESS")
                        .setTimestamp(System.currentTimeMillis())
                        .build();
            } catch (Exception e) {
                return StoreResponse.newBuilder()
                        .setSecretId(request.getSecretId())
                        .setStatus("ERROR: " + e.getMessage())
                        .build();
            }
        });
    }

    private static class StoredSecret {
        String data;
        String metadata;
        long timestamp;

        StoredSecret(String data, String metadata, long timestamp) {
            this.data = data;
            this.metadata = metadata;
            this.timestamp = timestamp;
        }
    }
}
