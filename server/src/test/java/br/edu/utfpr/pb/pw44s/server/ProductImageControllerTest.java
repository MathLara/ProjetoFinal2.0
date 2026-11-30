package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.AuthProvider;
import br.edu.utfpr.pb.pw44s.server.model.Product;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.AuthorityRepository;
import br.edu.utfpr.pb.pw44s.server.repository.ProductRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import br.edu.utfpr.pb.pw44s.server.service.UserService;
import br.edu.utfpr.pb.pw44s.server.storage.StorageException;
import br.edu.utfpr.pb.pw44s.server.storage.StorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.resttestclient.TestRestTemplate;
import org.springframework.boot.resttestclient.autoconfigure.AutoConfigureTestRestTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestRestTemplate
@ActiveProfiles("test")
public class ProductImageControllerTest {

    private static final byte[] PNG = {
            (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0, 1, 2, 3, 4};
    private static final byte[] JPEG = {
            (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0x10, 0x4A, 0x46, 0x49, 0x46, 0, 1, 2};

    @Autowired
    private TestRestTemplate rest;
    @Autowired
    private ProductRepository productRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private UserService userService;
    @Autowired
    private AuthorityRepository authorityRepository;
    @Autowired
    private PlatformTransactionManager transactionManager;

    @MockitoBean
    private StorageService storageService;

    private Long productId;
    private String adminToken;
    private String userToken;

    @BeforeEach
    public void setUp() {
        reset(storageService);
        productRepository.deleteAll();
        userRepository.deleteAll();

        Product product = productRepository.save(Product.builder()
                .name("Produto").description("Descricao").price(BigDecimal.TEN).build());
        productId = product.getId();

        userService.save(User.builder().username("comum1").displayName("Usuario Comum")
                .password("Senha123").build());
        createAdmin("admin1");
        adminToken = login("admin1");
        userToken = login("comum1");
    }

    @Test
    public void upload_asAdmin_storesImageAndReturnsImageName() {
        ResponseEntity<Map> response = upload(adminToken, PNG, "foto.png");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((String) response.getBody().get("imageName")).endsWith(".png");
        assertThat(response.getBody().get("contentType")).isEqualTo("image/png");

        ArgumentCaptor<String> objectName = ArgumentCaptor.forClass(String.class);
        verify(storageService).putObject(objectName.capture(), eq(PNG), eq("image/png"));
        assertThat(objectName.getValue()).doesNotContain("foto");
    }

    @Test
    public void upload_detectsTypeByContent_notByFileName() {
        ResponseEntity<Map> response = upload(adminToken, JPEG, "arquivo.png");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().get("contentType")).isEqualTo("image/jpeg");
    }

    @Test
    public void upload_whenFileIsNotAnImage_receivesBAD_REQUEST() {
        byte[] text = "isto nao e uma imagem, apenas texto".getBytes();

        ResponseEntity<Map> response = upload(adminToken, text, "imagem.png");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        verify(storageService, never()).putObject(anyString(), any(), anyString());
    }

    @Test
    public void upload_asCommonUser_receivesFORBIDDEN() {
        assertThat(upload(userToken, PNG, "a.png").getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        verify(storageService, never()).putObject(anyString(), any(), anyString());
    }

    @Test
    public void upload_withoutLogin_receivesUNAUTHORIZED() {
        assertThat(upload(null, PNG, "a.png").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }

    @Test
    public void upload_whenProductDoesNotExist_receivesNOT_FOUND() {
        ResponseEntity<Map> response = rest.exchange("/products/999999/image", HttpMethod.POST,
                multipart(adminToken, PNG, "a.png"), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void upload_whenStorageFails_receivesSERVICE_UNAVAILABLE() {
        doThrow(new StorageException("fora do ar")).when(storageService).putObject(anyString(), any(), anyString());

        ResponseEntity<Map> response = upload(adminToken, PNG, "a.png");

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
        assertThat(productRepository.findById(productId).orElseThrow().getImageName()).isNull();
    }

    @Test
    public void upload_twice_removesThePreviousImage() {
        String first = (String) upload(adminToken, PNG, "a.png").getBody().get("imageName");
        String second = (String) upload(adminToken, JPEG, "b.jpg").getBody().get("imageName");

        assertThat(second).isNotEqualTo(first);
        verify(storageService).removeObject(first);
    }

    @Test
    public void getImage_isPublicAndReturnsBytesWithContentType() {
        String imageName = (String) upload(adminToken, PNG, "a.png").getBody().get("imageName");
        when(storageService.getObject(imageName)).thenReturn(Optional.of(PNG));

        ResponseEntity<byte[]> response = rest.getForEntity("/products/" + productId + "/image", byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getContentType()).isEqualTo(MediaType.IMAGE_PNG);
        assertThat(response.getBody()).isEqualTo(PNG);
        assertThat(response.getHeaders().getETag()).isNotNull();
    }

    @Test
    public void getImage_whenNotModified_receivesNOT_MODIFIED() {
        String imageName = (String) upload(adminToken, PNG, "a.png").getBody().get("imageName");
        when(storageService.getObject(imageName)).thenReturn(Optional.of(PNG));
        String etag = rest.getForEntity("/products/" + productId + "/image", byte[].class)
                .getHeaders().getETag();

        HttpHeaders headers = new HttpHeaders();
        headers.setIfNoneMatch(etag);
        ResponseEntity<byte[]> response = rest.exchange("/products/" + productId + "/image",
                HttpMethod.GET, new HttpEntity<>(headers), byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_MODIFIED);
    }

    @Test
    public void getImage_whenProductHasNoImage_receivesNOT_FOUND() {
        ResponseEntity<byte[]> response = rest.getForEntity("/products/" + productId + "/image", byte[].class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    public void updateProductData_keepsTheUploadedImage() {
        String imageName = (String) upload(adminToken, PNG, "a.png").getBody().get("imageName");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"id\":" + productId + ",\"name\":\"Novo nome\",\"description\":\"Descricao\",\"price\":20.5}";
        ResponseEntity<Map> put = rest.exchange("/products", HttpMethod.PUT, new HttpEntity<>(json, headers), Map.class);

        assertThat(put.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(put.getBody().get("imageName")).isEqualTo(imageName);
        Product saved = productRepository.findById(productId).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Novo nome");
        assertThat(saved.getImageName()).isEqualTo(imageName);
    }

    @Test
    public void createProduct_ignoresImageNameSentByTheClient() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        headers.setContentType(MediaType.APPLICATION_JSON);
        String json = "{\"name\":\"Outro\",\"description\":\"D\",\"price\":5,\"imageName\":\"../segredo.png\",\"contentType\":\"text/html\"}";

        ResponseEntity<Map> response = rest.exchange("/products", HttpMethod.POST, new HttpEntity<>(json, headers), Map.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody().get("imageName")).isNull();
        assertThat(response.getBody().get("contentType")).isNull();
    }

    @Test
    public void deleteProduct_removesItsImageFromStorage() {
        String imageName = (String) upload(adminToken, PNG, "a.png").getBody().get("imageName");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);
        ResponseEntity<Void> response = rest.exchange("/products/" + productId, HttpMethod.DELETE,
                new HttpEntity<>(headers), Void.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        verify(storageService).removeObject(imageName);
    }

    private ResponseEntity<Map> upload(String token, byte[] content, String fileName) {
        return rest.exchange("/products/" + productId + "/image", HttpMethod.POST,
                multipart(token, content, fileName), Map.class);
    }

    private HttpEntity<MultiValueMap<String, Object>> multipart(String token, byte[] content, String fileName) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.MULTIPART_FORM_DATA);
        if (token != null) {
            headers.setBearerAuth(token);
        }
        MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
        body.add("image", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        });
        return new HttpEntity<>(body, headers);
    }

    private String login(String username) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<Map> response = rest.postForEntity("/login",
                new HttpEntity<>("{\"username\":\"" + username + "\",\"password\":\"Senha123\"}", headers), Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        return (String) response.getBody().get("token");
    }

    private void createAdmin(String username) {
        new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
            User admin = userService.save(User.builder().username(username).displayName("Administrador")
                    .password("Senha123").provider(AuthProvider.local).build());
            Set<br.edu.utfpr.pb.pw44s.server.model.Authority> authorities = new HashSet<>(admin.getUserAuthorities());
            authorities.add(authorityRepository.findByAuthority("ROLE_ADMIN"));
            admin.setUserAuthorities(authorities);
            userRepository.save(admin);
        });
    }
}
