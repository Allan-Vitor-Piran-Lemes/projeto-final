package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.ProductDTO;
import br.edu.utfpr.pb.pw45s.server.mapper.ProductMapper;
import br.edu.utfpr.pb.pw45s.server.model.Product;
import br.edu.utfpr.pb.pw45s.server.service.ICrudService;
import br.edu.utfpr.pb.pw45s.server.service.IProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Produtos", description = "Operações de gerenciamento de produtos, incluindo upload e download de imagens")
@RestController
@RequestMapping("products")
public class ProductController extends CrudController<Product, ProductDTO, Long> {
    private final ProductMapper productMapper;

    public ProductController(IProductService productService, ProductMapper productMapper) {
        this.productMapper = productMapper;
        ProductController.productService = productService;
    }

    private static IProductService productService;

    @Override
    protected ICrudService<Product, Long> getService() {
        return productService;
    }

    @Override
    protected ProductDTO toDto(Product entity) {
        return productMapper.toDto(entity);
    }

    @Override
    protected Product toEntity(ProductDTO dto) {
        return productMapper.toEntity(dto);
    }

    @Operation(summary = "Cadastrar produto com imagem",
            description = "Cria um novo produto enviando os dados e a imagem via multipart/form-data.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Produto criado com sucesso",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = Product.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    @PostMapping(value = "upload", consumes = {MediaType.MULTIPART_FORM_DATA_VALUE, MediaType.APPLICATION_OCTET_STREAM_VALUE})
    public Product saveProduct(
            @Parameter(description = "Dados do produto em JSON", required = true)
            @RequestPart("product") @Valid Product entity,
            @Parameter(description = "Arquivo de imagem do produto", required = true)
            @RequestPart("image") @Valid MultipartFile file) {
        return productService.save(entity, file);
    }

    @Operation(summary = "Download da imagem do produto",
            description = "Faz o download da imagem associada ao produto com o ID informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Imagem retornada com sucesso"),
            @ApiResponse(responseCode = "404", description = "Produto não encontrado")
    })
    @GetMapping(value = "download/{id}")
    public void downloadFile(
            @Parameter(description = "ID do produto", required = true) @PathVariable Long id,
            HttpServletResponse response) {
        productService.downloadFile(id, response);
    }

    @Operation(summary = "Listar produtos por categoria",
            description = "Retorna todos os produtos pertencentes à categoria informada.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de produtos retornada com sucesso")
    })
    @GetMapping("/category/{categoryId}")
    public ResponseEntity<List<ProductDTO>> getProductsByCategory(
            @Parameter(description = "ID da categoria", required = true) @PathVariable Long categoryId) {
        List<Product> products = productService.findAllByCategoryId(categoryId);
        List<ProductDTO> productsDTO = products.stream()
                .map(product -> productMapper.toDto(product))
                .collect(Collectors.toList());
        return ResponseEntity.ok(productsDTO);
    }
}
