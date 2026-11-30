package br.edu.utfpr.pb.pw44s.server.repository;

import br.edu.utfpr.pb.pw44s.server.model.Pedido;
import br.edu.utfpr.pb.pw44s.server.model.enums.StatusPedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long>, JpaSpecificationExecutor<Pedido> {

    List<Pedido> findByUsuarioUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Pedido> findWithLockById(Long id);

    @Query("select p.status, count(p) from Pedido p group by p.status")
    List<Object[]> countGroupedByStatus();

    @Query("select p.data, p.valorTotal from Pedido p where p.data >= :inicio and p.status in :status")
    List<Object[]> findDataValor(@Param("inicio") LocalDateTime inicio, @Param("status") Collection<StatusPedido> status);
}
