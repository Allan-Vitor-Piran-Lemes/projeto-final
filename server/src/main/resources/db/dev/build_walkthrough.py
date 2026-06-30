import os

project_path = r"c:\Users\Allan\Desktop\pw45s_Projeto_Final-main"
artifact_file = r"C:\Users\Allan\.gemini\antigravity\brain\0ce5c25d-e9f7-4d2e-941f-67b4aecc288c\walkthrough.md"

files_to_include = [
    # BACKEND
    ("server/pom.xml", "xml", "Gerencia dependências e builds do projeto Maven."),
    ("server/src/main/resources/application.properties", "properties", "Configurações gerais do servidor (H2 e Melhor Envio)."),
    ("server/src/main/resources/db/dev/V1.0__Init.sql", "sql", "Criação do schema inicial do banco de dados dev."),
    ("server/src/main/resources/db/dev/V1.1__Data.sql", "sql", "Dados de carga iniciais do banco de dados (Admin Allan incluso)."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/security/WebSecurity.java", "java", "Configurações de segurança e rotas públicas."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/security/JWTAuthenticationFilter.java", "java", "Filtro de autenticação de login (correção crítica do token)."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/model/User.java", "java", "Modelo do Usuário (UserDetails - liberação do active)."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/controller/UserController.java", "java", "Módulo de controle de ativação e role dos usuários."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/service/UserService.java", "java", "Serviço de cadastro de novos usuários com provider local."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/controller/OrderController.java", "java", "Controller de Pedidos e comprovante da Nota Fiscal."),
    ("server/src/main/java/br/edu/utfpr/pb/pw45s/server/service/FreightService.java", "java", "Serviço de cálculo de frete com fallback de contingência."),
    # FRONTEND
    ("client/src/commons/types.ts", "typescript", "Tipos e interfaces do TypeScript compartilhados."),
    ("client/src/lib/axios.ts", "typescript", "Configuração da API base de conexão com axios."),
    ("client/src/components/product-card/index.tsx", "tsx", "Componente visual do produto na listagem."),
    ("client/src/components/top-menu/index.tsx", "tsx", "Cabeçalho do site com link condicional para admin."),
    ("client/src/pages/cart-page/index.tsx", "tsx", "Página de visualização do carrinho de compras."),
    ("client/src/pages/checkout-summary-page/index.tsx", "tsx", "Resumo final da compra do cliente antes de fechar pedido."),
    ("client/src/pages/my-orders-page/index.tsx", "tsx", "Histórico de listagem de pedidos do cliente comum."),
    ("client/src/pages/my-orders-page/styles.css", "css", "Classes CSS de estilo e cores de badges do histórico de pedidos."),
    ("client/src/pages/product-detail-page/index.tsx", "tsx", "Ficha técnica e galeria de fotos do produto."),
    ("client/src/pages/auth-page/index.tsx", "tsx", "Página de login, registro e login automático pós-cadastro."),
    ("client/src/pages/admin-dashboard/index.tsx", "tsx", "Dashboard principal do Painel Administrativo."),
    ("client/src/pages/admin-dashboard/styles.css", "css", "Estilização geral do painel administrativo e modal."),
    ("client/src/pages/admin-dashboard/tabs/AdminUsersTab.tsx", "tsx", "Aba de ativação de usuários e demissão automática para cliente."),
    ("client/src/pages/admin-dashboard/tabs/AdminOrdersTab.tsx", "tsx", "Aba de alteração de status e upload customizado da NF em PDF."),
    ("client/src/pages/order-detail-page/index.tsx", "tsx", "Detalhes do pedido, timeline e download seguro da NF via Toast.")
]

with open(artifact_file, "w", encoding="utf-8") as out:
    out.write("# Walkthrough - Código Completo de Todos os 26 Arquivos Modificados\n\n")
    out.write("Este documento reúne a listagem completa, caminhos absolutos e o código-fonte integral de todos os 26 arquivos modificados no projeto.\n\n")
    
    out.write("## ☕ 1. Módulo do Backend (Java / Spring Boot)\n\n")
    
    backend_idx = 1
    frontend_idx = 1
    
    for relative_path, lang, desc in files_to_include:
        absolute_path = os.path.join(project_path, relative_path.replace("/", os.sep))
        is_backend = "server" in relative_path
        
        if not is_backend and backend_idx != 99:
            out.write("## 💻 2. Módulo do Frontend (React / TS / CSS)\n\n")
            backend_idx = 99 # flag to stop header
            
        header_num = f"1.{backend_idx}" if is_backend else f"2.{frontend_idx}"
        if is_backend:
            backend_idx += 1
        else:
            frontend_idx += 1
            
        filename = os.path.basename(relative_path)
        out.write(f"### 📄 {header_num}. [{filename}](file:///{absolute_path.replace(os.sep, '/')})\n")
        out.write(f"*   **Caminho local:** `{absolute_path}`\n")
        out.write(f"*   **O que faz:** {desc}\n\n")
        
        # Read file contents
        content = ""
        try:
            with open(absolute_path, "r", encoding="utf-8") as f:
                content = f.read()
        except Exception:
            try:
                with open(absolute_path, "r", encoding="latin-1") as f:
                    content = f.read()
            except Exception as e:
                content = f"// Erro ao ler arquivo: {str(e)}"
                
        out.write(f"```{lang}\n{content}\n```\n\n---\n\n")

print("Walkthrough compilado com sucesso em:", artifact_file)
