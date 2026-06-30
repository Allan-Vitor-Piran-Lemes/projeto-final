package br.edu.utfpr.pb.pw45s.server.repository;

import br.edu.utfpr.pb.pw45s.server.model.OrderLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface OrderLogRepository extends JpaRepository<OrderLog, Long> {

    List<OrderLog> findAllByOrderIdOrderByDataDesc(Long orderId);
    @Query("select l from OrderLog l where l.order.user.id = :userId order by l.data desc")
    List<OrderLog> findAllByOrderUserIdOrderByDataDesc(@Param("userId") Long userId);
    List<OrderLog> findAllByOrderByDataDesc();
}
