package br.edu.utfpr.pb.pw44s.server;

import org.springframework.jdbc.core.JdbcTemplate;

final class TestDb {

    private TestDb() {
    }

    static void clean(JdbcTemplate jdbc) {
        for (String tabela : new String[]{"tb_documento", "tb_historico_status", "tb_item_pedido", "tb_pedido",
                "tb_endereco", "tb_product", "tb_category", "tb_user_authorities", "tb_user"}) {
            jdbc.update("delete from " + tabela);
        }
    }
}
