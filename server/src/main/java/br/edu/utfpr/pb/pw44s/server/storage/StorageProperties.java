package br.edu.utfpr.pb.pw44s.server.storage;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "storage")
public class StorageProperties {

    private boolean enabled = false;

    private String endpoint;

    private String accessKey;

    private String secretKey;

    private String region = "us-east-1";

    private String bucketName = "commons";
}
