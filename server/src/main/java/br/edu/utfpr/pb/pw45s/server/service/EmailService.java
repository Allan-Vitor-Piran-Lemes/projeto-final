package br.edu.utfpr.pb.pw45s.server.service;

import br.edu.utfpr.pb.pw45s.server.model.Order;

public interface EmailService {

    void enviarNotificacaoStatus(Order order);
}
