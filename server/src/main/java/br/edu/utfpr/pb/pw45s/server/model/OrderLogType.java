package br.edu.utfpr.pb.pw45s.server.model;

public enum OrderLogType {

    ATUALIZACAO_STATUS("Atualização de status do pedido"),
    UPLOAD_COMPROVANTE("Upload de comprovante"),
    ENVIO_EMAIL("Envio de e-mail de notificação"),
    FALHA_ENVIO_EMAIL("Falha no envio de e-mail de notificação");

    private final String descricao;

    OrderLogType(String descricao) {
        this.descricao = descricao;
    }

    public String getDescricao() {
        return descricao;
    }
}
