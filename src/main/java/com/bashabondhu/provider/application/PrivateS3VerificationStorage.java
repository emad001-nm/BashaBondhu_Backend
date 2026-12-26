package com.bashabondhu.provider.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.presigner.model.PutObjectPresignRequest;

import java.net.URI;
import java.time.Duration;

@Component
public class PrivateS3VerificationStorage {
    @Value("${app.provider-verification.s3.endpoint:}") private String endpoint;
    @Value("${app.provider-verification.s3.region:us-east-1}") private String region;
    @Value("${app.provider-verification.s3.bucket:}") private String bucket;
    @Value("${app.provider-verification.s3.access-key:}") private String accessKey;
    @Value("${app.provider-verification.s3.secret-key:}") private String secretKey;
    @Value("${app.provider-verification.s3.path-style:true}") private boolean pathStyle;

    public String uploadUrl(String key, String contentType) {
        try (S3Presigner signer = createSigner()) {
            var request = PutObjectPresignRequest.builder().signatureDuration(Duration.ofMinutes(10))
                    .putObjectRequest(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build()).build();
            return signer.presignPutObject(request).url().toExternalForm();
        }
    }

    public byte[] download(String key) {
        try (S3Client client = createClient()) {
            return client.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build()).asByteArray();
        }
    }

    private S3Client createClient() {
        if (bucket.isBlank()) {
            throw new ConflictException("Provider document storage is not configured.");
        }
        var builder = S3Client.builder().region(Region.of(region))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build());
        applyCredentials(builder);
        if (!endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint));
        return builder.build();
    }

    private S3Presigner createSigner() {
        if (bucket.isBlank()) {
            throw new ConflictException("Provider document storage is not configured.");
        }
        var builder = S3Presigner.builder().region(Region.of(region))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build());
        applyCredentials(builder);
        if (!endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint));
        return builder.build();
    }

    private void applyCredentials(S3Client.Builder builder) {
        if (accessKey.isBlank() && secretKey.isBlank()) return; // Use the ECS task role credential chain.
        if (accessKey.isBlank() || secretKey.isBlank())
            throw new ConflictException("Provider document storage credentials are incomplete.");
        builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
    }

    private void applyCredentials(S3Presigner.Builder builder) {
        if (accessKey.isBlank() && secretKey.isBlank()) return; // Use the ECS task role credential chain.
        if (accessKey.isBlank() || secretKey.isBlank())
            throw new ConflictException("Provider document storage credentials are incomplete.");
        builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
    }
}
