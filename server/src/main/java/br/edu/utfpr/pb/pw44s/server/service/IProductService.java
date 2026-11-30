package br.edu.utfpr.pb.pw44s.server.service;

import br.edu.utfpr.pb.pw44s.server.model.Product;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface IProductService extends ICrudService<Product, Long> {
    List<Product> findByCategoryId(Long categoryId);

    Product uploadImage(Long id, MultipartFile file);

    ProductImage getImage(Long id);
}
