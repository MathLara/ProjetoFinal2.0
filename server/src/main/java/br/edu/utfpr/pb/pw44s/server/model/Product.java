package br.edu.utfpr.pb.pw44s.server.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tb_product")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    private String name;

    @NotNull
    @Column(length = 1024)
    private String description;

    @Column(length = 2048)
    private String imagemUrl;

    @Column(name = "image_name")
    private String imageName;

    @Column(name = "content_type", length = 50)
    private String contentType;

    private BigDecimal price;

    @ManyToOne
    @JoinColumn(name = "category_id" , referencedColumnName = "id")
    private Category category;
}
