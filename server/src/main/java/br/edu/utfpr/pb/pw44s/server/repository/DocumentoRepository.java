package br.edu.utfpr.pb.pw44s.server.repository;

import br.edu.utfpr.pb.pw44s.server.model.Documento;
import br.edu.utfpr.pb.pw44s.server.model.enums.TipoDocumento;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DocumentoRepository extends JpaRepository<Documento, Long> {

    List<Documento> findByPedidoIdOrderByDataUploadDescIdDesc(Long pedidoId);

    Optional<Documento> findByIdAndPedidoId(Long id, Long pedidoId);

    boolean existsByPedidoIdAndTipo(Long pedidoId, TipoDocumento tipo);
}
