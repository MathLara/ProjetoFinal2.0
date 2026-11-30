package br.edu.utfpr.pb.pw44s.server.storage;

import java.util.Optional;

public interface StorageService {

    void putObject(String objectName, byte[] content, String contentType);

    Optional<byte[]> getObject(String objectName);

    void removeObject(String objectName);
}
