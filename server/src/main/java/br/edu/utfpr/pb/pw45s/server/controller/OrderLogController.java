package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.OrderLogResponseDTO;
import br.edu.utfpr.pb.pw45s.server.model.OrderLog;
import br.edu.utfpr.pb.pw45s.server.service.OrderLogService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Logs de Pedido", description = "Operações de consulta ao histórico de mudanças de status dos pedidos")
@RestController
@RequestMapping("order-logs")
public class OrderLogController {

    private final OrderLogService orderLogService;

    public OrderLogController(OrderLogService orderLogService) {
        this.orderLogService = orderLogService;
    }

    @Operation(summary = "Listar logs de um pedido",
            description = "Retorna o histórico de alterações de status do pedido com o ID informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Logs retornados com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado ao pedido de outro usuário"),
            @ApiResponse(responseCode = "404", description = "Pedido não encontrado")
    })
    @GetMapping("/order/{orderId}")
    public ResponseEntity<List<OrderLogResponseDTO>> getLogsByOrder(
            @Parameter(description = "ID do pedido", required = true) @PathVariable Long orderId) {
        try {
            List<OrderLog> logs = orderLogService.findLogsByOrderId(orderId);
            return ResponseEntity.ok(toDtoList(logs));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @Operation(summary = "Listar logs dos meus pedidos",
            description = "Retorna todos os logs de alterações de status dos pedidos do usuário autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Logs retornados com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/myOrders")
    public ResponseEntity<List<OrderLogResponseDTO>> getMyLogs() {
        List<OrderLog> logs = orderLogService.findLogsByAuthenticatedUser();
        return ResponseEntity.ok(toDtoList(logs));
    }

    @Operation(summary = "Listar logs por usuário",
            description = "Retorna todos os logs de alterações dos pedidos de um usuário específico.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Logs retornados com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<OrderLogResponseDTO>> getLogsByUser(
            @Parameter(description = "ID do usuário", required = true) @PathVariable Long userId) {
        try {
            List<OrderLog> logs = orderLogService.findLogsByUserId(userId);
            return ResponseEntity.ok(toDtoList(logs));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    @Operation(summary = "Listar todos os logs",
            description = "Retorna todos os logs de alterações de status de todos os pedidos. Requer permissão de administrador.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Logs retornados com sucesso"),
            @ApiResponse(responseCode = "403", description = "Acesso negado")
    })
    @GetMapping
    public ResponseEntity<List<OrderLogResponseDTO>> getAllLogs() {
        try {
            List<OrderLog> logs = orderLogService.findAllLogs();
            return ResponseEntity.ok(toDtoList(logs));
        } catch (AccessDeniedException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
    }

    private List<OrderLogResponseDTO> toDtoList(List<OrderLog> logs) {
        return logs.stream().map(this::toDto).collect(Collectors.toList());
    }

    private OrderLogResponseDTO toDto(OrderLog log) {
        return OrderLogResponseDTO.builder()
                .id(log.getId())
                .orderId(log.getOrder().getId())
                .type(log.getType())
                .typeDescricao(log.getType().getDescricao())
                .description(log.getDescription())
                .data(log.getData())
                .build();
    }
}
