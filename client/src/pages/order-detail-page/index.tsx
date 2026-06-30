import { useEffect, useState, useRef } from "react";
import { useParams, useNavigate } from "react-router-dom";
import OrderService from "@/services/order-service";
// ** Importando a instância configurada do axios para fazer chamadas autenticadas
import { api } from "@/lib/axios";
import { IOrder } from "@/commons/types";
import { Button } from "primereact/button";
import { Toast } from "primereact/toast"; // ** Importando o componente de Toast do PrimeReact
import { OrderStatusTimeline } from "@/components/order-status-timeline"; // <-- IMPORTAÇÃO DA LINHA DO TEMPO
import './styles.css';

export const OrderDetailPage = () => {
    const { id } = useParams<{ id: string }>();
    const navigate = useNavigate();
    const [order, setOrder] = useState<IOrder | null>(null);
    const [loading, setLoading] = useState(true);

    const toast = useRef<Toast>(null);

    useEffect(() => {
        if (id) {
            const orderIdNum = parseInt(id);
            loadOrder(orderIdNum, false);
            // ** Configura um intervalo de polling silencioso a cada 5 segundos para sincronizar as mudanças de status e a timeline em tempo real
            const interval = setInterval(() => {
                loadOrder(orderIdNum, true);
            }, 5000);

            return () => clearInterval(interval);
        }
    }, [id]);

    const loadOrder = async (orderId: number, silent = false) => {
        if (!silent) setLoading(true);
        try {
            const response = await OrderService.findById(orderId);
            if (response.success && response.data) {
                setOrder(response.data as IOrder);
            }
        } catch (error) {
            console.error("Erro ao carregar detalhes do pedido", error);
        } finally {
            if (!silent) setLoading(false);
        }
    };

    // =======================================================================
    // 1. NOVO: Função para baixar a Nota Fiscal de forma autenticada usando Blob
    // =======================================================================
    // ** Faz o download do arquivo PDF passando os tokens de autenticação da sessão ativa
    const handleDownloadInvoice = async () => {
        if (id) {
            // ** Dispara notificação informativa nativa do PrimeReact informando o início do download
            toast.current?.show({ severity: 'info', summary: 'Download Iniciado', detail: 'Baixando a Nota Fiscal...', life: 2000 });
            try {
                const response = await api.get(`/orders/${id}/comprovante`, {
                    responseType: 'blob'
                });
                
                // ** Transforma os bytes recebidos em um arquivo PDF para download no navegador
                const blob = new Blob([response.data], { type: 'application/pdf' });
                const url = window.URL.createObjectURL(blob);
                const link = document.createElement('a');
                link.href = url;
                link.setAttribute('download', `nota-fiscal-pedido-${id}.pdf`);
                document.body.appendChild(link);
                link.click();
                
                // ** Remove o elemento temporário do DOM
                link.parentNode?.removeChild(link);
                window.URL.revokeObjectURL(url);

                // ** Dispara notificação de sucesso nativa do PrimeReact
                toast.current?.show({ severity: 'success', summary: 'Sucesso', detail: 'Nota Fiscal baixada com sucesso!', life: 3000 });
            } catch (err) {
                console.error("Erro ao baixar comprovante:", err);
                // ** Dispara erro em Toast nativo do PrimeReact em vez do alert do navegador
                toast.current?.show({ 
                    severity: 'error', 
                    summary: 'Erro', 
                    detail: 'Não foi possível efetuar o download do PDF. Verifique se o arquivo está disponível.', 
                    life: 4000 
                });
            }
        }
    };

    const getSubtotal = () => {
        if(!order?.items) return 0;
        return order.items.reduce((acc, item) => acc + (item.unit_price * item.quantity), 0);
    };

    const translatePayment = (method?: string) => {
        if (!method) return 'Não informado';
        const map: Record<string, string> = {
            'PIX': 'PIX', 'CREDIT_CARD': 'Cartão de Crédito',
            'DEBIT_CARD': 'Cartão de Débito', 'BOLETO': 'Boleto Bancário'
        };
        return map[method] || method;
    };

    if (loading) return <div className="text-center p-5">Carregando...</div>;
    if (!order) return <div className="text-center p-5">Pedido não encontrado.</div>;

    return (
        <div className="order-detail-container">
            {/* ** Componente Toast do PrimeReact para exibir mensagens de status de download e erros */}
            <Toast ref={toast} />
            <Button
                label="Voltar"
                icon="pi pi-arrow-left"
                onClick={() => navigate("/my-orders")} 
                className="p-button-rounded btn-back-red" 
            />
            <div className="detail-header">
                <h2>Pedido #{order.id}</h2>
                <span className="status-tag">Realizado em {new Date(order.data).toLocaleDateString()}</span>
            </div>

            {/* ======================================================================= */}
            {/* 2. NOVO: Componente Visual da Linha do Tempo do Pedido */}
            {/* ======================================================================= */}
            {/* ** Linha do tempo visual do status do pedido renderizada dinamicamente com base no status do banco */}
            <div className="detail-card timeline-card" style={{ marginBottom: '24px' }}>
                <OrderStatusTimeline currentStatus={order.status} />
            </div>

            {/* ======================================================================= */}
            {/* 3. NOVO: Seção para baixar a Nota Fiscal em PDF vinculada ao status */}
            {/* ======================================================================= */}
            {/* ** Renderiza uma seção de download amigável quando o status for EM_TRANSPORTE ou CONCLUIDO e houver Nota Fiscal associada */}
            {(order.status === 'EM_TRANSPORTE' || order.status === 'CONCLUIDO') && (
                <div className="detail-card invoice-download-card" style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center'
                }}>
                    <div>
                        <strong style={{ color: '#1e40af', display: 'block', fontSize: '16px' }}>📎 Nota Fiscal Disponível</strong>
                        <span style={{ fontSize: '14px', color: '#64748b' }}>O administrador anexou a documentação fiscal em PDF ao seu pedido.</span>
                    </div>
                    {/* ** Alterando o estilo para preenchimento azul escuro e escrita branca */}
                    <Button 
                        label="Baixar Nota Fiscal (PDF)" 
                        icon="pi pi-download" 
                        onClick={handleDownloadInvoice}
                        style={{ backgroundColor: '#1e40af', color: '#ffffff', border: 'none', fontWeight: 'bold' }}
                    />
                </div>
            )}
            {/* ======================================================================= */}

            <div className="detail-grid">
                <div className="detail-card products">
                    <h3>Itens do Pedido</h3>
                    {order.items?.map((item) => {
                        const imageUrl = item.product.image.startsWith('http') 
                            ? item.product.image 
                            // ** Correção da porta do backend de 8044 para 8080 para carregar a imagem estática do produto
                            : `http://localhost:8080${item.product.image}`;

                        return (
                            <div key={item.id} className="item-row">
                                <img 
                                    src={imageUrl} 
                                    className="item-img" 
                                    alt={item.product.name}
                                    onError={(e) => e.currentTarget.src="https://placehold.co/60x60?text=..."} 
                                />
                                <div className="item-info">
                                    <span>{item.product.name}</span>
                                    <small>Qtd: {item.quantity}</small>
                                </div>
                                <div className="item-price">{item.unit_price.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</div>
                            </div>
                        );
                    })}
                </div>

                <div className="side-column">
                    <div className="detail-card">
                        <h3>Endereço de Entrega</h3>
                        <p>{order.address?.logradouro}, {order.address?.numero}</p>
                        <p>{order.address?.bairro} - {order.address?.city}/{order.address?.estado || 'UF'}</p>
                        <p>CEP: {order.address?.cep}</p>
                        <div className="mt-3 pt-2 border-top-1 border-gray-200">
                            <strong>Forma de Pagamento:</strong>
                            <p>{translatePayment(order.paymentMethod)}</p>
                        </div>
                    </div>

                    <div className="detail-card totals">
                        <h3>Resumo</h3>
                        <div className="total-line">
                            <span>Subtotal</span>
                            <span>{getSubtotal().toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</span>
                        </div>
                        <div className="total-line">
                            <span>Frete</span>
                            <span>{(order.freight || 0).toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</span>
                        </div>
                        <div className="total-line total-final">
                            <span>Total</span>
                            <span>{order.total?.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' })}</span>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    );
};