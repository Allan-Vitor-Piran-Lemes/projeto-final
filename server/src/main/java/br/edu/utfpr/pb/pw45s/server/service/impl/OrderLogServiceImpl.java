package br.edu.utfpr.pb.pw45s.server.service.impl;

import br.edu.utfpr.pb.pw45s.server.model.Order;
import br.edu.utfpr.pb.pw45s.server.model.OrderLog;
import br.edu.utfpr.pb.pw45s.server.model.OrderLogType;
import br.edu.utfpr.pb.pw45s.server.model.User;
import br.edu.utfpr.pb.pw45s.server.repository.OrderLogRepository;
import br.edu.utfpr.pb.pw45s.server.repository.OrderRepository;
import br.edu.utfpr.pb.pw45s.server.service.AuthService;
import br.edu.utfpr.pb.pw45s.server.service.OrderLogService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class OrderLogServiceImpl implements OrderLogService {

    private static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final OrderLogRepository orderLogRepository;
    private final OrderRepository orderRepository;
    private final AuthService authService;

    public OrderLogServiceImpl(OrderLogRepository orderLogRepository,
                               OrderRepository orderRepository,
                               AuthService authService) {
        this.orderLogRepository = orderLogRepository;
        this.orderRepository = orderRepository;
        this.authService = authService;
    }

    @Override
    public void registrar(Order order, OrderLogType type, String description) {
        try {
            OrderLog log = OrderLog.builder()
                    .order(order)
                    .type(type)
                    .description(description)
                    .data(LocalDateTime.now())
                    .build();
            orderLogRepository.save(log);
        } catch (Exception e) {
            log.error("Falha ao registrar log do pedido #{}: {}",
                    order != null ? order.getId() : null, e.getMessage(), e);
        }
    }

    @Override
    public List<OrderLog> findLogsByOrderId(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Pedido não encontrado: " + orderId));

        User authenticatedUser = authService.getAuthenticatedUser();

        if (!isAdmin(authenticatedUser) && order.getUser().getId() != authenticatedUser.getId()) {
            throw new AccessDeniedException("Você não tem permissão para visualizar os logs deste pedido.");
        }

        return orderLogRepository.findAllByOrderIdOrderByDataDesc(orderId);
    }

    @Override
    public List<OrderLog> findLogsByAuthenticatedUser() {
        User authenticatedUser = authService.getAuthenticatedUser();
        return orderLogRepository.findAllByOrderUserIdOrderByDataDesc(authenticatedUser.getId());
    }

    @Override
    public List<OrderLog> findLogsByUserId(Long userId) {
        User authenticatedUser = authService.getAuthenticatedUser();

        if (!isAdmin(authenticatedUser)) {
            throw new AccessDeniedException("Apenas administradores podem visualizar logs de outros usuários.");
        }

        return orderLogRepository.findAllByOrderUserIdOrderByDataDesc(userId);
    }

    @Override
    public List<OrderLog> findAllLogs() {
        User authenticatedUser = authService.getAuthenticatedUser();

        if (!isAdmin(authenticatedUser)) {
            throw new AccessDeniedException("Apenas administradores podem visualizar todos os logs.");
        }

        return orderLogRepository.findAllByOrderByDataDesc();
    }

    private boolean isAdmin(User user) {
        return user.getUserAuthorities() != null && user.getUserAuthorities().stream()
                .anyMatch(authority -> ROLE_ADMIN.equals(authority.getAuthority()));
    }
}
