package br.edu.utfpr.pb.pw45s.server.service.impl;

import br.edu.utfpr.pb.pw45s.server.minio.service.MinioService;
import br.edu.utfpr.pb.pw45s.server.model.Order;
import br.edu.utfpr.pb.pw45s.server.model.OrderLogType;
import br.edu.utfpr.pb.pw45s.server.service.EmailService;
import br.edu.utfpr.pb.pw45s.server.service.OrderLogService;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

@Service
@Slf4j
public class EmailServiceImpl implements EmailService {

    private static final String BUCKET_COMPROVANTES = "comprovantes";

    private final JavaMailSender mailSender;
    private final MinioService minioService;
    private final OrderLogService orderLogService;

    public EmailServiceImpl(JavaMailSender mailSender,
                            MinioService minioService,
                            OrderLogService orderLogService) {
        this.mailSender = mailSender;
        this.minioService = minioService;
        this.orderLogService = orderLogService;
    }

    @Override
    @Async
    public void enviarNotificacaoStatus(Order order) {
        String emailDestinatario = order.getUser().getEmail();
        if (emailDestinatario == null || emailDestinatario.isBlank()) {
            log.warn("Pedido #{} sem e-mail cadastrado no usuario. Notificacao nao enviada.", order.getId());
            orderLogService.registrar(
                    order,
                    OrderLogType.FALHA_ENVIO_EMAIL,
                    "Notificação não enviada: usuário sem e-mail cadastrado."
            );
            return;
        }

        byte[] anexoBytes = null;
        if (order.getComprovantePdf() != null) {
            anexoBytes = baixarComprovante(order);
        }

        try {
            MimeMessage message = mailSender.createMimeMessage();
            boolean temAnexo = anexoBytes != null;
            MimeMessageHelper helper = new MimeMessageHelper(message, temAnexo, "UTF-8");

            helper.setTo(emailDestinatario);
            helper.setSubject("Atualização do pedido #" + order.getId());
            helper.setText(construirTexto(order, temAnexo));

            if (temAnexo) {
                String nomeArquivo = "comprovante-pedido-" + order.getId() + ".pdf";
                helper.addAttachment(nomeArquivo, new ByteArrayResource(anexoBytes));
            }

            mailSender.send(message);
            log.info("E-mail de notificacao enviado para {} - Pedido #{} - Status: {}",
                    emailDestinatario, order.getId(), order.getStatus());

            orderLogService.registrar(
                    order,
                    OrderLogType.ENVIO_EMAIL,
                    "E-mail de notificação enviado para " + emailDestinatario +
                            " (status: " + order.getStatus().getDescricao() + ")" +
                            (temAnexo ? " com comprovante anexado" : "")
            );

        } catch (MessagingException e) {
            log.error("Falha ao enviar e-mail de notificacao para o pedido #{}: {}",
                    order.getId(), e.getMessage(), e);

            orderLogService.registrar(
                    order,
                    OrderLogType.FALHA_ENVIO_EMAIL,
                    "Falha ao enviar e-mail para " + emailDestinatario + ": " + e.getMessage()
            );
        }
    }

    private byte[] baixarComprovante(Order order) {
        try (InputStream stream = minioService.downloadObject(BUCKET_COMPROVANTES, order.getComprovantePdf())) {
            if (stream == null) {
                log.warn("Comprovante do pedido #{} nao encontrado no MinIO. Anexo nao incluido.", order.getId());
                return null;
            }
            return stream.readAllBytes();
        } catch (IOException e) {
            log.error("Falha ao baixar comprovante do pedido #{} do MinIO: {}", order.getId(), e.getMessage(), e);
            return null;
        }
    }

    private String construirTexto(Order order, boolean temAnexo) {
        String nomeUsuario = order.getUser().getDisplayName() != null
                ? order.getUser().getDisplayName()
                : order.getUser().getUsername();

        StringBuilder sb = new StringBuilder();
        sb.append("Olá, ").append(nomeUsuario).append("!\n\n");
        sb.append("O status do seu pedido foi atualizado.\n\n");
        sb.append("Pedido: #").append(order.getId()).append("\n");
        sb.append("Novo status: ").append(order.getStatus().getDescricao()).append("\n");

        if (temAnexo) {
            sb.append("\nO comprovante do pedido está anexado a este e-mail.\n");
        }

        sb.append("\nObrigado pela preferência!");
        return sb.toString();
    }
}
