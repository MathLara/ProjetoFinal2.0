package br.edu.utfpr.pb.pw44s.server.service.impl;

import br.edu.utfpr.pb.pw44s.server.model.Product;
import br.edu.utfpr.pb.pw44s.server.repository.ProductRepository;
import br.edu.utfpr.pb.pw44s.server.service.IProductService;
import br.edu.utfpr.pb.pw44s.server.service.ProductImage;
import br.edu.utfpr.pb.pw44s.server.storage.ImageTypeDetector;
import br.edu.utfpr.pb.pw44s.server.storage.ImageTypeDetector.DetectedImage;
import br.edu.utfpr.pb.pw44s.server.storage.StorageException;
import br.edu.utfpr.pb.pw44s.server.storage.StorageService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class ProductServiceImpl extends CrudServiceImpl<Product, Long> implements IProductService {

    private final ProductRepository productRepository;
    private final ObjectProvider<StorageService> storageProvider;

    public ProductServiceImpl(ProductRepository productRepository,
                              ObjectProvider<StorageService> storageProvider) {
        this.productRepository = productRepository;
        this.storageProvider = storageProvider;
    }

    @Override
    protected JpaRepository<Product, Long> getRepository() {
        return this.productRepository;
    }

    @Override
    public List<Product> findByCategoryId(Long categoryId) {
        return this.productRepository.findByCategoryId(categoryId);
    }

    @Override
    @Transactional
    public Product save(Product entity) {
        if (entity.getId() != null) {
            productRepository.findById(entity.getId()).ifPresent(existing -> {
                entity.setImageName(existing.getImageName());
                entity.setContentType(existing.getContentType());
            });
        }
        return super.save(entity);
    }

    @Override
    @Transactional
    public Product uploadImage(Long id, MultipartFile file) {
        StorageService storage = requireStorage();
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Não foi possível ler o arquivo enviado.");
        }
        DetectedImage image = ImageTypeDetector.detect(content)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Envie uma imagem nos formatos JPEG, PNG, GIF ou WEBP."));

        String objectName = UUID.randomUUID().toString().replace("-", "") + "." + image.extension();
        try {
            storage.putObject(objectName, content, image.contentType());
        } catch (StorageException e) {
            log.error(e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Armazenamento de imagens indisponível.");
        }

        String previousImage = product.getImageName();
        product.setImageName(objectName);
        product.setContentType(image.contentType());
        Product saved = productRepository.save(product);

        removeQuietly(storage, previousImage);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public ProductImage getImage(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Produto não encontrado."));
        if (product.getImageName() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "O produto não possui imagem.");
        }

        StorageService storage = requireStorage();
        try {
            byte[] content = storage.getObject(product.getImageName())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagem não encontrada."));
            return new ProductImage(product.getImageName(), product.getContentType(), content);
        } catch (StorageException e) {
            log.error(e.getMessage(), e);
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Armazenamento de imagens indisponível.");
        }
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Product product = productRepository.findById(id).orElse(null);
        super.deleteById(id);
        if (product != null && product.getImageName() != null) {
            removeQuietly(storageProvider.getIfAvailable(), product.getImageName());
        }
    }

    private StorageService requireStorage() {
        StorageService storage = storageProvider.getIfAvailable();
        if (storage == null) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "O armazenamento de imagens não está configurado.");
        }
        return storage;
    }

    private void removeQuietly(StorageService storage, String objectName) {
        if (storage == null || objectName == null) {
            return;
        }
        try {
            storage.removeObject(objectName);
        } catch (StorageException e) {
            log.warn("Não foi possível remover a imagem '{}': {}", objectName, e.getMessage());
        }
    }
}
