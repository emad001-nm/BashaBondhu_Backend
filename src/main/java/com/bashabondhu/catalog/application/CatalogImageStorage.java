package com.bashabondhu.catalog.application;

import com.bashabondhu.common.exception.ConflictException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.core.sync.RequestBody;
import java.net.URI;
import java.util.UUID;

@Component
public class CatalogImageStorage {
    @Value("${app.catalog-media.s3.endpoint:}") private String endpoint;
    @Value("${app.catalog-media.s3.region:us-east-1}") private String region;
    @Value("${app.catalog-media.s3.bucket:}") private String bucket;
    @Value("${app.catalog-media.s3.access-key:}") private String accessKey;
    @Value("${app.catalog-media.s3.secret-key:}") private String secretKey;
    @Value("${app.catalog-media.s3.public-base-url:}") private String publicBaseUrl;
    @Value("${app.catalog-media.s3.path-style:true}") private boolean pathStyle;

    public String upload(byte[] bytes, String contentType, String extension) {
        if (bucket.isBlank() || publicBaseUrl.isBlank())
            throw new ConflictException("Category image storage is not configured. Set the catalog S3 bucket and public base URL.");
        if (accessKey.isBlank() != secretKey.isBlank())
            throw new ConflictException("Category image storage credentials are incomplete.");
        String key = "service-categories/" + UUID.randomUUID() + "." + extension;
        try (S3Client client = client()) {
            client.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType)
                    .cacheControl("public, max-age=31536000, immutable").build(), RequestBody.fromBytes(bytes));
        }
        return publicBaseUrl.replaceAll("/+$", "") + "/" + key;
    }

    private S3Client client() {
        var builder = S3Client.builder().region(Region.of(region))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(pathStyle).build());
        if (!accessKey.isBlank())
            builder.credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create(accessKey, secretKey)));
        if (!endpoint.isBlank()) builder.endpointOverride(URI.create(endpoint));
        return builder.build();
    }
}
