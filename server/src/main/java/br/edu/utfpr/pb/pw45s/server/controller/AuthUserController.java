package br.edu.utfpr.pb.pw45s.server.controller;

import br.edu.utfpr.pb.pw45s.server.dto.UserDTO;
import br.edu.utfpr.pb.pw45s.server.mapper.UserMapper;
import br.edu.utfpr.pb.pw45s.server.model.User;
import br.edu.utfpr.pb.pw45s.server.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@Tag(name = "Autenticação - Usuário Atual", description = "Operações para obter informações do usuário autenticado")
@RestController
@RequestMapping("auth")
public class AuthUserController {

    private final AuthService authService;
    private final UserMapper userMapper;

    public AuthUserController(AuthService authService, UserMapper userMapper) {
        this.authService = authService;
        this.userMapper = userMapper;
    }

    @Operation(summary = "Obter informações do usuário autenticado",
            description = "Retorna os dados do usuário atualmente autenticado via token JWT.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Informações do usuário retornadas com sucesso",
                    content = @Content(mediaType = "application/json",
                            schema = @Schema(implementation = UserDTO.class))),
            @ApiResponse(responseCode = "401", description = "Usuário não autenticado")
    })
    @GetMapping("user-info")
    public UserDTO getUserInfo(Principal principal) {
        String username = principal.getName();
        User user = (User) authService.loadUserByUsername(username);
        return userMapper.toDto(user);
    }
}
