package br.edu.utfpr.pb.pw44s.server.storage;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Optional;

@Service
@ConditionalOnProperty(name = "storage.enabled", havingValue = "true")
public class S3StorageService implements StorageService {

    private final S3Client s3Client;
    private final String bucketName;
    private volatile boolean bucketReady = false;

    public S3StorageService(S3Client s3Client, StorageProperties properties) {
        this.s3Client = s3Client;
        this.bucketName = properties.getBucketName();
    }

    @Override
    public void putObject(String objectName, byte[] content, String contentType) {
        try {
            ensureBucket();
            s3Client.putObject(
                    PutObjectRequest.builder()
                            .bucket(bucketName)
                            .key(objectName)
                            .contentType(contentType)
                            .build(),
                    RequestBody.fromBytes(content));
        } catch (SdkException e) {
            throw new StorageException("Falha ao gravar o arquivo no armazenamento.", e);
        }
    }

    @Override
    public Optional<byte[]> getObject(String objectName) {
        try {
            return Optional.of(s3Client.getObjectAsBytes(
                    GetObjectRequest.builder().bucket(bucketName).key(objectName).build()).asByteArray());
        } catch (NoSuchKeyException | NoSuchBucketException e) {
            return Optional.empty();
        } catch (SdkException e) {
            throw new StorageException("Falha ao ler o arquivo no armazenamento.", e);
        }
    }

    @Override
    public void removeObject(String objectName) {
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder().bucket(bucketName).key(objectName).build());
        } catch (SdkException e) {
            throw new StorageException("Falha ao remover o arquivo do armazenamento.", e);
        }
    }

    private void ensureBucket() {
        if (bucketReady) {
            return;
        }
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucketName).build());
        } catch (NoSuchBucketException e) {
            createBucket();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                createBucket();
            } else {
                throw e;
            }
        }
        bucketReady = true;
    }

    private void createBucket() {
        s3Client.createBucket(CreateBucketRequest.builder().bucket(bucketName).build());
    }
}
