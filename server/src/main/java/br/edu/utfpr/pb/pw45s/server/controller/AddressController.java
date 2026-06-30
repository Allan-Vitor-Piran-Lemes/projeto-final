package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.AddressDTO;
import br.edu.utfpr.pb.pw45s.server.mapper.AddressMapper;
import br.edu.utfpr.pb.pw45s.server.model.Address;
import br.edu.utfpr.pb.pw45s.server.model.User;
import br.edu.utfpr.pb.pw45s.server.service.AuthService;
import br.edu.utfpr.pb.pw45s.server.service.IAddressService;
import br.edu.utfpr.pb.pw45s.server.service.ICrudService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "Endereços", description = "Operações de gerenciamento de endereços dos usuários")
@RestController
@RequestMapping("addresses")
public class AddressController extends CrudController<Address, AddressDTO, Long> {
    private final IAddressService addressService;
    private final AddressMapper addressMapper;
    private final AuthService authService;

    public AddressController(IAddressService addressService, AddressMapper addressMapper, AuthService authService) {
        this.addressService = addressService;
        this.addressMapper = addressMapper;
        this.authService = authService;
    }

    @Override
    protected ICrudService<Address, Long> getService() {
        return addressService;
    }

    @Override
    protected AddressDTO toDto(Address entity) {
        return addressMapper.toDto(entity);
    }

    @Override
    protected Address toEntity(AddressDTO dto) {
        return addressMapper.toEntity(dto);
    }

    @Override
    @Operation(summary = "Criar novo endereço",
            description = "Cria um novo endereço associado ao usuário autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Endereço criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados inválidos"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @PostMapping
    public ResponseEntity<AddressDTO> create(@RequestBody @Valid AddressDTO dto) {
        User authenticatedUser = authService.getAuthenticatedUser();
        Address address = addressMapper.toEntity(dto);
        address.setUser(authenticatedUser);
        Address saved = addressService.save(address);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(addressMapper.toDto(saved));
    }

    @Operation(summary = "Listar endereços por usuário",
            description = "Retorna todos os endereços cadastrados para o usuário com o ID informado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de endereços retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/user/{userId}")
    public ResponseEntity<List<AddressDTO>> getAddressByUser(
            @Parameter(description = "ID do usuário", required = true) @PathVariable Long userId) {
        List<Address> addresses = addressService.findAllByUserId(userId);
        List<AddressDTO> addressDTO = addresses.stream()
                .map(address -> addressMapper.toDto(address))
                .collect(Collectors.toList());
        return ResponseEntity.ok(addressDTO);
    }

    @Operation(summary = "Listar meus endereços",
            description = "Retorna todos os endereços do usuário autenticado.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Lista de endereços retornada com sucesso"),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("/my_address")
    public ResponseEntity<List<AddressDTO>> getMyAddress() {
        Long userId = authService.getAuthenticatedUserId();
        List<Address> addresses = addressService.findAllByUserId(userId);
        List<AddressDTO> addressDTOs = addresses.stream()
                .map(addressMapper::toDto)
                .collect(Collectors.toList());
        return ResponseEntity.ok(addressDTOs);
    }
}
