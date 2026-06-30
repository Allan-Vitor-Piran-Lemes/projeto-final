$projectPath = "c:\Users\Allan\Desktop\pw45s_Projeto_Final-main"
$artifactFile = "C:\Users\Allan\.gemini\antigravity\brain\0ce5c25d-e9f7-4d2e-941f-67b4aecc288c\walkthrough.md"

$files = @(
    # BACKEND
    @("server/pom.xml", "xml", "Gerencia dependências e builds do projeto Maven."),
    @("server/src/main/resources/application.properties", "properties", "Configurações gerais do servidor (H2 e Melhor Envio)."),
    @("server/src/main/resources/db/dev/V1.0__Init.sql", "sql", "Criação do schema inicial do banco de dados dev."),
    @("server/src/main/resources/db/dev/V1.1__Data.sql", "sql", "Dados de carga iniciais do banco de dados (Admin Allan incluso)."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/security/WebSecurity.java", "java", "Configurações de segurança e rotas públicas."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/security/JWTAuthenticationFilter.java", "java", "Filtro de autenticação de login (correção crítica do token)."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/model/User.java", "java", "Modelo do Usuário (UserDetails - liberação do active)."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/controller/UserController.java", "java", "Módulo de controle de ativação e role dos usuários."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/service/UserService.java", "java", "Serviço de cadastro de novos usuários com provider local."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/controller/OrderController.java", "java", "Controller de Pedidos e comprovante da Nota Fiscal."),
    @("server/src/main/java/br/edu/utfpr/pb/pw45s/server/service/FreightService.java", "java", "Serviço de cálculo de frete com fallback de contingência."),
    # FRONTEND
    @("client/src/commons/types.ts", "typescript", "Tipos e interfaces do TypeScript compartilhados."),
    @("client/src/lib/axios.ts", "typescript", "Configuração da API base de conexão com axios."),
    @("client/src/components/product-card/index.tsx", "tsx", "Componente visual do produto na listagem."),
    @("client/src/components/top-menu/index.tsx", "tsx", "Cabeçalho do site com link condicional para admin."),
    @("client/src/pages/cart-page/index.tsx", "tsx", "Página de visualização do carrinho de compras."),
    @("client/src/pages/checkout-summary-page/index.tsx", "tsx", "Resumo final da compra do cliente antes de fechar pedido."),
    @("client/src/pages/my-orders-page/index.tsx", "tsx", "Histórico de listagem de pedidos do cliente comum."),
    @("client/src/pages/my-orders-page/styles.css", "css", "Classes CSS de estilo e cores de badges do histórico de pedidos."),
    @("client/src/pages/product-detail-page/index.tsx", "tsx", "Ficha técnica e galeria de fotos do produto."),
    @("client/src/pages/auth-page/index.tsx", "tsx", "Página de login, registro e login automático pós-cadastro."),
    @("client/src/pages/admin-dashboard/index.tsx", "tsx", "Dashboard principal do Painel Administrativo."),
    @("client/src/pages/admin-dashboard/styles.css", "css", "Estilização geral del painel administrativo e modal."),
    @("client/src/pages/admin-dashboard/tabs/AdminUsersTab.tsx", "tsx", "Aba de ativação de usuários e demissão automática para cliente."),
    @("client/src/pages/admin-dashboard/tabs/AdminOrdersTab.tsx", "tsx", "Aba de alteração de status e upload customizado da NF em PDF."),
    @("client/src/pages/order-detail-page/index.tsx", "tsx", "Detalhes do pedido, timeline e download seguro da NF via Toast.")
)

$out = New-Object System.Text.StringBuilder
[void]$out.AppendLine("# Walkthrough - Código Completo de Todos os 26 Arquivos Modificados")
[void]$out.AppendLine("Este documento reúne a listagem completa, caminhos locais e o código-fonte integral de todos os 26 arquivos modificados no projeto.`n")
[void]$out.AppendLine("## ☕ 1. Módulo do Backend (Java / Spring Boot)`n")

$bIdx = 1
$fIdx = 1
$hasFrontendHeader = $false

foreach ($f in $files) {
    $relPath = $f[0]
    $lang = $f[1]
    $desc = $f[2]
    
    $isBackend = $relPath.Contains("server")
    if (-not $isBackend -and -not $hasFrontendHeader) {
        [void]$out.AppendLine("## 💻 2. Módulo do Frontend (React / TS / CSS)`n")
        $hasFrontendHeader = $true
    }
    
    $num = if ($isBackend) { "1.$bIdx" } else { "2.$fIdx" }
    if ($isBackend) { $bIdx++ } else { $fIdx++ }
    
    $absPath = Join-Path $projectPath $relPath.Replace("/", "\")
    $filename = Split-Path $absPath -Leaf
    
    [void]$out.AppendLine("### 📄 $num. [$filename](file:///$($absPath.Replace('\', '/')))")
    [void]$out.AppendLine("*   **Caminho local:** `$absPath``n")
    [void]$out.AppendLine("*   **O que faz:** $desc`n")
    
    if (Test-Path $absPath) {
        $content = Get-Content -Raw -Path $absPath -Encoding UTF8
        [void]$out.AppendLine("\``\`$lang`n$content`n\`\`\`")
    } else {
        [void]$out.AppendLine("\``\`$lang`n// Arquivo não encontrado`n\`\`\`")
    }
    [void]$out.AppendLine("`n---`n")
}

[System.IO.File]::WriteAllText($artifactFile, $out.ToString(), [System.Text.Encoding]::UTF8)
Write-Output "Walkthrough compilado com sucesso!"
