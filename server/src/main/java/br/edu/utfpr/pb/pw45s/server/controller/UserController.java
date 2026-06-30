package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.UserDTO;
import br.edu.utfpr.pb.pw45s.server.mapper.UserMapper;
import br.edu.utfpr.pb.pw45s.server.model.User;
import br.edu.utfpr.pb.pw45s.server.service.UserService;
import br.edu.utfpr.pb.pw45s.server.utils.GenericResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Optional;

@Tag(name = "Usuários", description = "Operações de gerenciamento de usuários")
@RestController
@RequestMapping("users")
@Slf4j
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;

    @Autowired
    private br.edu.utfpr.pb.pw45s.server.repository.UserRepository userRepository; // Injeção direta para facilitar

    public UserController(UserService userService, UserMapper userMapper) {
        this.userService = userService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "Cadastrar novo usuário",
            description = "Cria um novo usuário no sistema. Endpoint público, não requer autenticação.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Usuário criado com sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = GenericResponse.class))),
            @ApiResponse(responseCode = "400", description = "Dados inválidos ou usuário já existente")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<GenericResponse> createUser(@RequestBody @Valid UserDTO userDTO) {
        this.userService.save(userMapper.toEntity(userDTO));
        log.info("User created with username: {}", userDTO.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED).body(new GenericResponse("Usuário salvo com sucesso"));
    }

    // NOVA ROTA: Listar todos os usuários na tabela do Admin
    @GetMapping
    @Operation(summary = "Listar todos os usuários", description = "Retorna todos os usuários cadastrados. Uso do Admin.")
    public ResponseEntity<List<User>> getAllUsers() {
        return ResponseEntity.ok(userRepository.findAll());
    }

    // NOVA ROTA: Ativar ou inativar o usuário pelo Painel Admin
    @PutMapping("/{id}/toggle-active")
    @Operation(summary = "Alternar status ativo/inativo do usuário", description = "Ativa ou inativa uma conta.")
    public ResponseEntity<?> toggleActive(@PathVariable Long id) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) return ResponseEntity.notFound().build();

        User user = userOpt.get();
        boolean newActive = !user.isActive();
        user.setActive(newActive); // Inverte o booleano (se tá ativo desativa, se tá inativo ativa)

        // ** Atualiza automaticamente a role baseado no novo status:
        // ** Ativo = Administrador (ROLE_ADMIN), Inativo = Cliente Comum (ROLE_USER)
        br.edu.utfpr.pb.pw45s.server.model.Authority authority = new br.edu.utfpr.pb.pw45s.server.model.Authority();
        if (newActive) {
            authority.setId(2L); // ID correspondente a ROLE_ADMIN no banco
            authority.setAuthority("ROLE_ADMIN");
        } else {
            authority.setId(1L); // ID correspondente a ROLE_USER / Cliente Comum no banco
            authority.setAuthority("ROLE_USER");
        }
        user.getUserAuthorities().clear();
        user.getUserAuthorities().add(authority);

        userRepository.save(user);

        return ResponseEntity.ok(new GenericResponse("Status do usuário alterado com sucesso"));
    }

    // NOVA ROTA: Permite ao Admin alterar a Role/Permissão do usuário
    @PutMapping("/{id}/change-role")
    @Operation(summary = "Alterar perfil do usuário", description = "Muda o perfil entre CLIENT e ADMIN.")
    public ResponseEntity<?> changeRole(@PathVariable Long id, @RequestParam String role) {
        Optional<User> userOpt = userRepository.findById(id);
        if (userOpt.isEmpty()) return ResponseEntity.notFound().build();

        User user = userOpt.get();

        // Busca a autoridade correspondente no banco do Humberto
        br.edu.utfpr.pb.pw45s.server.model.Authority authority = new br.edu.utfpr.pb.pw45s.server.model.Authority();
        if (role.toUpperCase().equals("ADMIN")) {
            authority.setId(2L); // ID correspondente à ROLE_ADMIN no script do banco
            authority.setAuthority("ROLE_ADMIN");
        } else {
            authority.setId(1L); // ID correspondente à ROLE_USER / CLIENT
            authority.setAuthority("ROLE_USER");
        }

        user.getUserAuthorities().clear();
        user.getUserAuthorities().add(authority);
        userRepository.save(user);

        return ResponseEntity.ok(new GenericResponse("Permissão alterada com sucesso"));
    }
}
