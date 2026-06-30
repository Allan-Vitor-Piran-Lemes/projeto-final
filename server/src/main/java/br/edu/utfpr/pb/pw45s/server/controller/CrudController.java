package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.service.ICrudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;

// T = class type, D = dto type, ID = attribute related to primary key type
public abstract class CrudController<T, D, ID extends Serializable> {

    protected abstract ICrudService<T, ID> getService();

    protected abstract D toDto(T entity);

    protected abstract T toEntity(D dto);

    private D convertToDto(T entity) {
        return toDto(entity);
    }

    private T convertToEntity(D entityDto) {
        return toEntity(entityDto);
    }

    @Operation(summary = "Listar todos os registros", description = "Retorna uma lista com todos os registros disponíveis.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista retornada com sucesso")
    })
    @GetMapping //http://ip-api:port/request-mapping
    public ResponseEntity<List<D>> findAll() {
        return ResponseEntity.ok(getService().findAll().stream().map(this::convertToDto).collect(Collectors.toList()));
    }

    @Operation(summary = "Listar registros paginados", description = "Retorna uma página de registros com suporte a ordenação.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Página retornada com sucesso")
    })
    @GetMapping("page")  //http://ip-api:port/request-mapping/page?page=1&size=5
    public ResponseEntity<Page<D>> findAll(
            @Parameter(description = "Número da página (iniciando em 0)", required = true) @RequestParam int page,
            @Parameter(description = "Quantidade de registros por página", required = true) @RequestParam int size,
            @Parameter(description = "Campo para ordenação") @RequestParam(required = false) String order,
            @Parameter(description = "Ordenação ascendente (true) ou descendente (false)") @RequestParam(required = false) Boolean asc) {
        PageRequest pageRequest = PageRequest.of(page, size);
        if (order != null && asc != null) {
            pageRequest = PageRequest.of(page, size, asc ? Sort.Direction.ASC : Sort.Direction.DESC, order);
        }
        return ResponseEntity.ok(getService().findAll(pageRequest).map(this::convertToDto));
    }

    @Operation(summary = "Buscar registro por ID", description = "Retorna um único registro com base no ID informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro encontrado"),
            @ApiResponse(responseCode = "204", description = "Registro não encontrado")
    })
    @GetMapping("{id}")
    public ResponseEntity<D> findOne(
            @Parameter(description = "ID do registro", required = true) @PathVariable ID id) {
        T entity = getService().findById(id);
        if (entity != null) {
            return ResponseEntity.ok(convertToDto(entity));
        } else {
            return ResponseEntity.noContent().build();
        }
    }

    @Operation(summary = "Criar novo registro", description = "Cria e persiste um novo registro.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Registro criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    @PostMapping
    public ResponseEntity<D> create(@RequestBody @Valid D entity) {
        return ResponseEntity.status(HttpStatus.CREATED).body(convertToDto(getService().save(convertToEntity(entity))));

    }

    @Operation(summary = "Atualizar registro", description = "Atualiza um registro existente com base no ID.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Registro atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos")
    })
    @PutMapping("{id}")
    public ResponseEntity<D> update(
            @Parameter(description = "ID do registro", required = true) @PathVariable ID id,
            @RequestBody @Valid D entity) {
        return ResponseEntity.status(HttpStatus.OK).body(convertToDto(getService().save(convertToEntity(entity))));
    }

    @Operation(summary = "Verificar existência por ID", description = "Retorna true se o registro com o ID informado existir.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Verificação realizada com sucesso")
    })
    @GetMapping("exists/{id}")
    public ResponseEntity<Boolean> exists(
            @Parameter(description = "ID do registro", required = true) @PathVariable ID id) {
        return ResponseEntity.ok(getService().exists(id));
    }

    @Operation(summary = "Contar registros", description = "Retorna o total de registros cadastrados.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Contagem realizada com sucesso")
    })
    @GetMapping("count")
    public ResponseEntity<Long> count() {
        return ResponseEntity.ok(getService().count());
    }

    @Operation(summary = "Excluir registro", description = "Remove o registro com o ID informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Registro excluído com sucesso"),
            @ApiResponse(responseCode = "404", description = "Registro não encontrado")
    })
    @DeleteMapping("{id}")
    public ResponseEntity<Void> delete(
            @Parameter(description = "ID do registro", required = true) @PathVariable ID id) {
        getService().deleteById(id);
        return ResponseEntity.noContent().build();
    }

}
