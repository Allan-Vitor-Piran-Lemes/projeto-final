package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.FreightRequestDTO;
import br.edu.utfpr.pb.pw45s.server.dto.FreightResponseDTO;
import br.edu.utfpr.pb.pw45s.server.service.FreightService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Frete", description = "Operações de cálculo de frete com base no CEP e valor do pedido")
@RestController
@RequestMapping("freight")
public class FreightController {

    @Autowired
    private FreightService freightService;

    @Operation(summary = "Calcular frete",
            description = "Calcula o valor e prazo de entrega do frete mais barato com base no CEP de destino e no valor total do carrinho.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Frete calculado com sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = FreightResponseDTO.class))),
            @ApiResponse(responseCode = "400", description = "CEP inválido ou ausente")
    })
    @PostMapping("/calculate")
    public ResponseEntity<FreightResponseDTO> calculateFreight(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    description = "Dados para o cálculo de frete: CEP de destino e valor total do carrinho",
                    required = true,
                    content = @Content(schema = @Schema(implementation = FreightRequestDTO.class)))
            @RequestBody FreightRequestDTO freightRequest) {
        if (freightRequest.getCep() == null || freightRequest.getCep().length() < 8) {
            return ResponseEntity.badRequest().build();
        }
        String cleanCep = freightRequest.getCep().replaceAll("\\D", "");
        FreightResponseDTO response = freightService.calculateCheapestFreight(
                cleanCep,
                freightRequest.getTotalValue()
        );

        return ResponseEntity.ok(response);
    }
}
