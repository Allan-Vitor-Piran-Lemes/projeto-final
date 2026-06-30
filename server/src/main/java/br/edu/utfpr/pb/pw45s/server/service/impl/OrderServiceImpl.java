package br.edu.utfpr.pb.pw45s.server.service.impl;

import br.edu.utfpr.pb.pw45s.server.minio.payload.FileResponse;
import br.edu.utfpr.pb.pw45s.server.minio.service.MinioService;
import br.edu.utfpr.pb.pw45s.server.model.Order;
import br.edu.utfpr.pb.pw45s.server.model.OrderLogType;
import br.edu.utfpr.pb.pw45s.server.model.OrderStatus;
import br.edu.utfpr.pb.pw45s.server.repository.OrderRepository;
import br.edu.utfpr.pb.pw45s.server.service.EmailService;
import br.edu.utfpr.pb.pw45s.server.service.IOrderService;
import br.edu.utfpr.pb.pw45s.server.service.OrderLogService;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderServiceImpl extends CrudServiceImpl<Order, Long> implements IOrderService {

    private final OrderRepository orderRepository;
    private final MinioService minioService;
    private final EmailService emailService;
    private final OrderLogService orderLogService;

    private static final String BUCKET_COMPROVANTES = "comprovantes";

    public OrderServiceImpl(OrderRepository orderRepository,
                            MinioService minioService,
                            EmailService emailService,
                            OrderLogService orderLogService) {
        this.orderRepository = orderRepository;
        this.minioService = minioService;
        this.emailService = emailService;
        this.orderLogService = orderLogService;
    }

    @Override
    protected JpaRepository<Order, Long> getRepository() {
        return orderRepository;
    }

    @Override
    public List<Order> findAllByUserId(Long id) {
        return orderRepository.findAllByUserId(id);
    }

    @Override
    public Order findOrderById(Long id) {
        return orderRepository.findById(id).orElse(null);
    }

    @Override
    public List<Order> findAllByStatus(OrderStatus status) {
        return orderRepository.findAllByStatus(status);
    }

    @Override
    public List<Order> findAllByUserUsername(String username) {
        return orderRepository.findAllByUserUsername(username);
    }

    @Override
    public List<Order> findAllByUserIdAndStatus(Long userId, OrderStatus status) {
        return orderRepository.findAllByUserIdAndStatus(userId, status);
    }

    @Override
    public List<Order> findAllByDataBetween(LocalDateTime start, LocalDateTime end) {
        return orderRepository.findAllByDataBetween(start, end);
    }

    @Override
    public List<Order> findAllByUserIdAndDataBetween(Long userId, LocalDateTime start, LocalDateTime end) {
        return orderRepository.findAllByUserIdAndDataBetween(userId, start, end);
    }

    @Override
    public Order updateStatus(Long orderId, OrderStatus status) {
        if (status == OrderStatus.EM_TRANSPORTE) {
            throw new RuntimeException(
                    "Para marcar o pedido como 'Em transporte' é necessário anexar o comprovante de envio. "
            );
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Pedido não encontrado: " + orderId));

        OrderStatus statusAnterior = order.getStatus();
        order.setStatus(status);
        Order saved = orderRepository.save(order);

        orderLogService.registrar(
                saved,
                OrderLogType.ATUALIZACAO_STATUS,
                "Status alterado de " + statusAnterior.getDescricao() + " para " + status.getDescricao()
        );

        emailService.enviarNotificacaoStatus(saved);

        return saved;
    }

    @Override
    @Transactional
    public Order marcarComoEnviado(Long orderId, MultipartFile file) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Pedido não encontrado: " + orderId));

        if (order.getStatus() != OrderStatus.PAGO) {
            throw new RuntimeException(
                    "O pedido só pode ser marcado como enviado quando o status atual for 'Pago'. " +
                            "Status atual: " + order.getStatus().getDescricao()
            );
        }

        if (file == null || file.isEmpty()) {
            throw new RuntimeException("É obrigatório anexar o comprovante de envio para marcar o pedido como enviado.");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.equals("application/pdf")) {
            throw new RuntimeException("Apenas arquivos PDF são aceitos como comprovante.");
        }

        FileResponse fileResponse = minioService.putObject(file, BUCKET_COMPROVANTES, "application/pdf");
        if (fileResponse == null) {
            throw new RuntimeException("Falha ao fazer upload do comprovante no MinIO.");
        }

        if (order.getComprovantePdf() != null) {
            minioService.removeObject(BUCKET_COMPROVANTES, order.getComprovantePdf());
        }

        OrderStatus statusAnterior = order.getStatus();
        order.setComprovantePdf(fileResponse.getFilename());
        order.setStatus(OrderStatus.EM_TRANSPORTE);
        Order saved = orderRepository.save(order);

        orderLogService.registrar(
                saved,
                OrderLogType.UPLOAD_COMPROVANTE,
                "Comprovante de envio anexado ao pedido: " + fileResponse.getFilename()
        );

        orderLogService.registrar(
                saved,
                OrderLogType.ATUALIZACAO_STATUS,
                "Status alterado de " + statusAnterior.getDescricao() + " para " + OrderStatus.EM_TRANSPORTE.getDescricao()
        );
        emailService.enviarNotificacaoStatus(saved);
        return saved;
    }
}
