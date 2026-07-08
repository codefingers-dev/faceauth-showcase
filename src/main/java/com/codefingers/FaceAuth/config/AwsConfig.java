package com.codefingers.FaceAuth.config;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.rekognition.RekognitionClient;

/**
 * AWS Configuration for making RekognitionClient available as Spring Bean
 * This allows FaceValidationUtil to inject RekognitionClient
 */
@Slf4j
@Configuration
//@Profile("aws")  // Only active when AWS profile is used
public class AwsConfig {

    @Value("${aws.accessKeyId}")
    private String accessKeyId;

    @Value("${aws.secretAccessKey}")
    private String secretKey;

    @Value("${aws.region}")
    private String region;

    @Bean
    public RekognitionClient rekognitionClient() {
        log.info("Creating RekognitionClient bean with region: {}", region);

        AwsBasicCredentials credentials = AwsBasicCredentials.create(accessKeyId, secretKey);

        RekognitionClient client = RekognitionClient.builder()
                .region(Region.of(region))
                .credentialsProvider(StaticCredentialsProvider.create(credentials))
                .build();

        log.info("RekognitionClient bean created successfully");
        return client;
    }
}
