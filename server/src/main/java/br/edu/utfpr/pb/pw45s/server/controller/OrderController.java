package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.*;
import br.edu.utfpr.pb.pw45s.server.mapper.AddressMapper;
import br.edu.utfpr.pb.pw45s.server.mapper.OrderMapper;
import br.edu.utfpr.pb.pw45s.server.mapper.ProductMapper;
import br.edu.utfpr.pb.pw45s.server.minio.service.MinioService;
import br.edu.utfpr.pb.pw45s.server.model.*;
import br.edu.utfpr.pb.pw45s.server.repository.OrderRepository;
import br.edu.utfpr.pb.pw45s.server.service.AuthService;
import br.edu.utfpr.pb.pw45s.server.service.ICrudService;
import br.edu.utfpr.pb.pw45s.server.service.IOrderItensService;
import br.edu.utfpr.pb.pw45s.server.service.IOrderService;
import cn.hutool.core.io.resource.InputStreamResource;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Pedidos", description = "Operações de gerenciamento de pedidos, incluindo criação, atualização de status e download de comprovante")
@RestController
@RequestMapping("orders")
public class OrderController extends CrudController<Order, OrderDTO, Long> {
    private final IOrderService orderService;
    private final IOrderItensService orderItensService;
    private final OrderMapper orderMapper;
    private final AddressMapper addressMapper;
    private final AuthService authService;
    private final ProductMapper productMapper;
    private final OrderRepository orderRepository;
    private final MinioService minioService;

    private static final String BUCKET_COMPROVANTES = "comprovantes";

    public OrderController(IOrderService orderService,
                           IOrderItensService orderItensService,
                           OrderMapper orderMapper,
                           AuthService authService,
                           OrderRepository orderRepository,
                           AddressMapper addressMapper,
                           ProductMapper productMapper,
                           MinioService minioService) {
        this.orderService = orderService;
        this.orderItensService = orderItensService;
        this.orderMapper = orderMapper;
        this.authService = authService;
        this.orderRepository = orderRepository;
        this.addressMapper = addressMapper;
        this.productMapper = productMapper;
        this.minioService = minioService;
    }

    @Override
    protected ICrudService<Order, Long> getService() {
        return orderService;
    }

    @Override
    protected OrderDTO toDto(Order entity) {
        return orderMapper.toDto(entity);
    }

    @Override
    protected Order toEntity(OrderDTO dto) {
        return orderMapper.toEntity(dto);
    }

    @Operation(summary = "Listar meus pedidos",
            description = "Retorna todos os pedidos do usuário autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de pedidos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/my_orders")
    public ResponseEntity<List<OrderResponseDTO>> getMyOrders() {
        User user = authService.getAuthenticatedUser();
        List<Order> orders = orderRepository.findByUser(user);

        List<OrderResponseDTO> response = orders.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar pedidos por status",
            description = "Retorna todos os pedidos do usuário autenticado filtrados pelo status informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de pedidos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/status/{status}")
    public ResponseEntity<List<OrderResponseDTO>> getOrderByStatus(
            @Parameter(description = "Status do pedido (AGUARDANDO_PAGAMENTO, PAGO, EM_TRANSPORTE, CONCLUIDO)", required = true)
            @PathVariable OrderStatus status,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        List<Order> orders;
        // SE FOR ADMIN: busca os pedidos globalmente de todo o sistema
        if (isAdmin) {
            orders = orderService.findAllByStatus(status);
        } else {
            // SE FOR CLIENTE: busca apenas os dele
            Long userId = authService.getAuthenticatedUserId();
            orders = orderService.findAllByUserIdAndStatus(userId, status);
        }

        List<OrderResponseDTO> response = orders.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar pedidos por cliente",
            description = "Retorna todos os pedidos do cliente com o username informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de pedidos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/client/{username}")
    public ResponseEntity<List<OrderResponseDTO>> getOrderByClient(
            @Parameter(description = "Username do cliente", required = true) @PathVariable String username) {

        List<Order> orders = orderService.findAllByUserUsername(username);

        List<OrderResponseDTO> response = orders.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Listar pedidos por período",
            description = "Retorna todos os pedidos do usuário autenticado dentro do intervalo de datas informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de pedidos retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/date")
    public ResponseEntity<List<OrderResponseDTO>> getOrderByDate(
            @Parameter(description = "Data/hora de início (formato ISO: yyyy-MM-ddTHH:mm:ss)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @Parameter(description = "Data/hora de fim (formato ISO: yyyy-MM-ddTHH:mm:ss)", required = true)
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        List<Order> orders;
        // SE FOR ADMIN: traz tudo dentro daquele período globalmente
        if (isAdmin) {
            orders = orderService.findAllByDataBetween(start, end);
        } else {
            // SE FOR CLIENTE: traz apenas as dele
            Long userId = authService.getAuthenticatedUserId();
            orders = orderService.findAllByUserIdAndDataBetween(userId, start, end);
        }

        List<OrderResponseDTO> response = orders.stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());

        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Detalhe do pedido",
            description = "Retorna os detalhes completos de um pedido específico do usuário autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Detalhes do pedido retornados com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado ao pedido de outro usuário"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado")
    })
    @GetMapping("/detail/{id}")
    public ResponseEntity<OrderResponseDTO> getOrderDetail(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long id,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO
        Order order = orderService.findOrderById(id);
        if (order == null) return ResponseEntity.notFound().build();

        Long userId = authService.getAuthenticatedUserId();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        // CORREÇÃO: Bloqueia se for diferente E não for admin
        if (order.getUser().getId() != userId && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        return ResponseEntity.ok(convertToResponseDTO(order));
    }

    private OrderResponseDTO convertToResponseDTO(Order order) {
        OrderResponseDTO dto = new OrderResponseDTO();
        dto.setId(order.getId());
        dto.setData(order.getData());
        dto.setTotal(order.getTotalOrder());
        dto.setFreight(order.getFreight());
        dto.setPaymentMethod(order.getPaymentMethod());
        dto.setStatus(order.getStatus());
        dto.setStatusDescricao(order.getStatus().getDescricao());

        if (order.getAddress() != null) {
            dto.setAddress(addressMapper.toDto(order.getAddress()));
        }

        if (order.getItems() != null) {
            List<OrderItensResponseDTO> itemsDto = order.getItems().stream().map(item -> {
                OrderItensResponseDTO iDto = new OrderItensResponseDTO();
                iDto.setId(item.getId());
                iDto.setQuantity((int) item.getQuantity());

                iDto.setUnit_price(item.getUnit_price());

                if (item.getProduct() != null) {
                    iDto.setProduct(productMapper.toDto(item.getProduct()));
                }
                return iDto;
            }).collect(Collectors.toList());
            dto.setItems(itemsDto);
        }

        return dto;
    }

    @Override
    @Operation(summary = "Criar novo pedido",
            description = "Cria um novo pedido para o usuário autenticado com status inicial AGUARDANDO_PAGAMENTO.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Pedido criado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = OrderDTO.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @PostMapping
    @Transactional
    public ResponseEntity<OrderDTO> create(@Valid @RequestBody OrderDTO orderDTO) {
        User authenticatedUser = authService.getAuthenticatedUser();

        Order order = new Order();
        order.setStatus(OrderStatus.AGUARDANDO_PAGAMENTO);
        order.setData(java.time.LocalDateTime.now());
        order.setUser(authenticatedUser);

        order.setAddress(addressMapper.toEntity(orderDTO.getAddress()));
        order.setFreight(orderDTO.getFreight());
        order.setPaymentMethod(orderDTO.getPaymentMethod());

        order = orderService.save(order);

        if (orderDTO.getItems() != null && !orderDTO.getItems().isEmpty()) {
            Order finalOrder = order;
            List<OrderItens> orderItensList = orderDTO.getItems().stream()
                    .map(itemDTO -> {
                        OrderItens item = new OrderItens();
                        item.setOrder(finalOrder);

                        Product product = new Product();
                        product.setId(itemDTO.getProductId());
                        item.setProduct(product);
                        item.setQuantity((double) itemDTO.getQuantity());

                        item.setUnit_price(itemDTO.getUnit_price());
                        return item;
                    })
                    .collect(Collectors.toList());

            orderItensService.saveAll(orderItensList);
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(orderMapper.toDto(order));
    }

    @Operation(summary = "Marcar pedido como PAGO",
            description = "Atualiza o status do pedido para PAGO. Apenas o dono do pedido pode executar esta ação.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status atualizado com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado")
    })
    @PostMapping("/{id}/pago")
    public ResponseEntity<OrderResponseDTO> receberPagamento(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long id,
            Authentication authentication) {

        Long userId = authService.getAuthenticatedUserId();
        Order order = orderService.findOrderById(id);
        if (order == null) return ResponseEntity.notFound().build();

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        if (order.getUser().getId() != userId && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        Order updated = orderService.updateStatus(id, OrderStatus.PAGO);
        return ResponseEntity.ok(convertToResponseDTO(updated));
    }

    @Operation(summary = "Marcar pedido como EM_TRANSPORTE com comprovante",
            description = "Atualiza o status do pedido para EM_TRANSPORTE e faz upload do comprovante PDF no MinIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status atualizado e comprovante enviado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Erro no upload do comprovante"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado")
    })
    @PostMapping(value = "/{id}/enviado", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> receberEnvio(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long id,
            @Parameter(description = "Arquivo PDF do comprovante de envio", required = true)
            @RequestParam("file") MultipartFile file,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO

        Long userId = authService.getAuthenticatedUserId();
        Order order = orderService.findOrderById(id);
        if (order == null) return ResponseEntity.notFound().build();

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        // CORREÇÃO: Permite que o Admin execute o envio mesmo se não for o dono do pedido
        if (order.getUser().getId() != userId && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }

        try {
            Order updated = orderService.marcarComoEnviado(id, file);
            return ResponseEntity.ok(convertToResponseDTO(updated));
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    @Operation(summary = "Marcar pedido como CONCLUIDO",
            description = "Atualiza o status do pedido para CONCLUIDO. Apenas o dono do pedido pode executar esta ação.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Status updated com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado")
    })
    @PostMapping("/{id}/concluido")
    public ResponseEntity<OrderResponseDTO> receberConclusao(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long id,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO
        Long userId = authService.getAuthenticatedUserId();
        Order order = orderService.findOrderById(id);
        if (order == null) return ResponseEntity.notFound().build();

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        // CORREÇÃO: Admin ganha bypass na conclusão da entrega
        if (order.getUser().getId() != userId && !isAdmin) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Order updated = orderService.updateStatus(id, OrderStatus.CONCLUIDO);
        return ResponseEntity.ok(convertToResponseDTO(updated));
    }

    @Operation(summary = "Download do comprovante de envio",
            description = "Faz o download do comprovante PDF do pedido armazenado no MinIO.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Comprovante retornado com sucesso",
                    content = @Content(mediaType = "application/pdf")),
            @ApiResponse(responseCode = "403", description = "Acesso negado"),
            @ApiResponse(responseCode = "404", description = "Pedido ou comprovante não encontrado")
    })
    @GetMapping("/{id}/comprovante")
    public ResponseEntity<InputStreamResource> downloadComprovante(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long id,
            Authentication authentication) { // <-- ADICIONADO PARAMETRO DE AUTENTICAÇÃO
        Order order = orderService.findOrderById(id);
        if (order == null) return ResponseEntity.notFound().build();

        Long userId = authService.getAuthenticatedUserId();
        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(r -> r.getAuthority().equals("ROLE_ADMIN"));

        // CORREÇÃO: Admin ou o dono podem baixar o PDF da Nota Fiscal do MinIO
        if (order.getUser().getId() != userId && !isAdmin)
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();

        if (order.getComprovantePdf() == null)
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();

        InputStream stream = minioService.downloadObject(BUCKET_COMPROVANTES, order.getComprovantePdf());

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"comprovante-pedido-" + id + ".pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(new InputStreamResource(stream));
    }

    // NOVA ROTA: Retorna as contagens agrupadas por status para os cards do dashboard do Admin
    @GetMapping("/dashboard/summary")
    public ResponseEntity<?> getDashboardSummary() {
        List<Order> allOrders = orderRepository.findAll();
        java.util.Map<String, Long> summary = new java.util.HashMap<>();

        summary.put("AGUARDANDO_PAGAMENTO", allOrders.stream().filter(o -> o.getStatus() == OrderStatus.AGUARDANDO_PAGAMENTO).count());
        summary.put("PAGO", allOrders.stream().filter(o -> o.getStatus() == OrderStatus.PAGO).count());
        summary.put("EM_TRANSPORTE", allOrders.stream().filter(o -> o.getStatus() == OrderStatus.EM_TRANSPORTE).count());
        summary.put("CONCLUIDO", allOrders.stream().filter(o -> o.getStatus() == OrderStatus.CONCLUIDO).count());

        return ResponseEntity.ok(summary);
    }
}