package br.edu.utfpr.pb.pw45s.server.dto;

import br.edu.utfpr.pb.pw45s.server.model.OrderLogType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class OrderLogResponseDTO {

    private Long id;
    private Long orderId;
    private OrderLogType type;
    private String typeDescricao;
    private String description;
    private LocalDateTime data;
}