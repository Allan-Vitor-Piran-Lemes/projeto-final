package br.edu.utfpr.pb.pw45s.server.service;

import br.edu.utfpr.pb.pw45s.server.model.Order;
import br.edu.utfpr.pb.pw45s.server.model.OrderLog;
import br.edu.utfpr.pb.pw45s.server.model.OrderLogType;

import java.util.List;

public interface OrderLogService {

    void registrar(Order order, OrderLogType type, String description);

    List<OrderLog> findLogsByOrderId(Long orderId);

    List<OrderLog> findLogsByAuthenticatedUser();

    List<OrderLog> findLogsByUserId(Long userId);

    List<OrderLog> findAllLogs();
}
