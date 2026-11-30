package br.edu.utfpr.pb.pw44s.server;

import br.edu.utfpr.pb.pw44s.server.model.Category;
import br.edu.utfpr.pb.pw44s.server.model.User;
import br.edu.utfpr.pb.pw44s.server.repository.CategoryRepository;
import br.edu.utfpr.pb.pw44s.server.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "spring.flyway.locations=classpath:db/migration,classpath:db/seed")
public class FlywaySeedTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private long count(String sql) {
        return jdbc.queryForObject(sql, Long.class);
    }

    @Test
    public void seed_createsUsersProfilesProductsAndOrders() {
        assertThat(count("select count(*) from tb_authority")).isEqualTo(4);
        assertThat(count("select count(*) from tb_user")).isEqualTo(8);
        assertThat(count("select count(*) from tb_product")).isEqualTo(8);
        assertThat(count("select count(*) from tb_pedido")).isEqualTo(26);
        assertThat(count("select count(*) from tb_item_pedido")).isEqualTo(51);
        assertThat(count("select count(*) from tb_historico_status")).isEqualTo(100);
    }

    @Test
    public void seed_hasOneUserPerProfileAndOneInactiveWithoutProfile() {
        assertThat(count("select count(*) from tb_user u join tb_user_authorities ua on ua.user_id = u.id "
                + "join tb_authority a on a.id = ua.authority_id where a.authority = 'ROLE_ADMIN'")).isEqualTo(1);
        assertThat(count("select count(*) from tb_user u join tb_user_authorities ua on ua.user_id = u.id "
                + "join tb_authority a on a.id = ua.authority_id where a.authority = 'ROLE_OPERADOR'")).isEqualTo(1);
        assertThat(count("select count(*) from tb_user u join tb_user_authorities ua on ua.user_id = u.id "
                + "join tb_authority a on a.id = ua.authority_id where a.authority = 'ROLE_VISUALIZADOR'")).isEqualTo(1);
        assertThat(count("select count(*) from tb_user u where u.ativo = false "
                + "and not exists (select 1 from tb_user_authorities ua where ua.user_id = u.id)")).isEqualTo(1);
    }

    @Test
    public void seed_coversAllOrderStatuses() {
        assertThat(count("select count(distinct status) from tb_pedido")).isEqualTo(6);
    }

    @Test
    public void seed_ordersSpanTheLastTwelveMonths() {
        assertThat(count("select count(*) from tb_pedido where data < current_timestamp - interval '300' day"))
                .isGreaterThan(0);
        assertThat(count("select count(*) from tb_pedido where data > current_timestamp - interval '30' day"))
                .isGreaterThan(0);
    }

    @Test
    public void newRecords_continueRightAfterTheSeed() {
        User user = userRepository.save(User.builder()
                .username("novo@teste.com").displayName("Novo Teste").password("x").build());
        assertThat(user.getId()).isEqualTo(9L);

        Category category = categoryRepository.save(Category.builder().name("Nova categoria").build());
        assertThat(category.getId()).isEqualTo(6L);

        jdbc.update("insert into tb_endereco (rua, numero, bairro, cidade, estado, cep, user_id) "
                + "values ('Rua Nova', '1', 'Centro', 'Pato Branco', 'PR', '85500-000', ?)", user.getId());
        assertThat(count("select max(id) from tb_endereco")).isEqualTo(5L);

        jdbc.update("insert into tb_pedido (data, valor_total, status, forma_pagamento, user_id) "
                + "values (current_timestamp, 10.00, 'AGUARDANDO_PAGAMENTO', 'PIX', ?)", user.getId());
        assertThat(count("select max(id) from tb_pedido")).isEqualTo(27L);

        jdbc.update("delete from tb_pedido where user_id = ?", user.getId());
        jdbc.update("delete from tb_endereco where user_id = ?", user.getId());
        categoryRepository.delete(category);
        userRepository.delete(user);
    }
}
