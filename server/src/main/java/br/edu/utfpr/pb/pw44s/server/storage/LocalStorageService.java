package br.edu.utfpr.pb.pw44s.server.storage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;

@Service
@ConditionalOnProperty(name = "storage.enabled", havingValue = "false", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private final Path base;

    public LocalStorageService(@Value("${storage.local-dir:uploads}") String localDir) {
        this.base = Paths.get(localDir).toAbsolutePath().normalize();
    }

    @Override
    public void putObject(String objectName, byte[] content, String contentType) {
        try {
            Path target = resolve(objectName);
            Files.createDirectories(target.getParent());
            Files.write(target, content);
        } catch (IOException e) {
            throw new StorageException("Falha ao gravar o arquivo em disco.", e);
        }
    }

    @Override
    public Optional<byte[]> getObject(String objectName) {
        try {
            Path target = resolve(objectName);
            return Files.isRegularFile(target) ? Optional.of(Files.readAllBytes(target)) : Optional.empty();
        } catch (IOException e) {
            throw new StorageException("Falha ao ler o arquivo em disco.", e);
        }
    }

    @Override
    public void removeObject(String objectName) {
        try {
            Files.deleteIfExists(resolve(objectName));
        } catch (IOException e) {
            throw new StorageException("Falha ao remover o arquivo em disco.", e);
        }
    }

    private Path resolve(String objectName) {
        Path target = base.resolve(objectName).normalize();
        if (!target.startsWith(base)) {
            throw new StorageException("Nome de arquivo inválido.");
        }
        return target;
    }
}
