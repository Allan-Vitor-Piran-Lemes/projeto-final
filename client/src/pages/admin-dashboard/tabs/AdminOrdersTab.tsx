import React, { useState, useEffect } from 'react';
// ** Importando a instância configurada do axios com autenticação
import { api } from '@/lib/axios';

interface UserInfo {
  id: number;
  username: string;
  displayName: string;
  email: string;
}

interface Order {
  id: number;
  status: string;
  total: number;
  data: string;
  user?: UserInfo;
}

interface TabProps { 
  searchTerm: string; 
  // ** Recebendo a função showToast do componente pai para notificações bonitas do PrimeReact
  showToast: (severity: 'success' | 'info' | 'warn' | 'error', summary: string, detail: string) => void;
}

// ** Mapeamento auxiliar do status do enum do backend para descrição em português no frontend
const getStatusDescricao = (status: string) => {
  switch (status) {
    case 'AGUARDANDO_PAGAMENTO': return 'Aguardando pagamento';
    case 'PAGO': return 'Pago';
    case 'EM_TRANSPORTE': return 'Em transporte';
    case 'CONCLUIDO': return 'Concluído';
    default: return status;
  }
};

export const AdminOrdersTab: React.FC<TabProps> = ({ searchTerm, showToast }) => {
  const [orders, setOrders] = useState<Order[]>([]);
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
  const [orderDetail, setOrderDetail] = useState<any | null>(null);
  const [loadingDetail, setLoadingDetail] = useState<boolean>(false);
  const [file, setFile] = useState<File | null>(null);
  const [newStatus, setNewStatus] = useState<string>('');

  const fetchOrders = async () => {
    try {
      // ** Chamada autenticada para listar todos os pedidos
      const response = await api.get('/orders');
      setOrders(response.data);
    } catch (error) {
      console.error('Erro ao listar pedidos:', error);
    }
  };

  useEffect(() => { 
    fetchOrders(); 
  }, []);

  // ** Função executada ao clicar no botão de "Processar" pedido
  const handleProcessClick = async (order: Order) => {
    setSelectedOrder(order);
    setNewStatus(order.status);
    setLoadingDetail(true);
    setFile(null);
    setOrderDetail(null);
    try {
      // ** Chamada autenticada para buscar detalhes completos e itens do pedido
      const response = await api.get(`/orders/detail/${order.id}`);
      setOrderDetail(response.data);
    } catch (err) {
      console.error('Erro ao carregar itens do pedido:', err);
    } finally {
      setLoadingDetail(false);
    }
  };

  const handleSaveChanges = async () => {
    if (!selectedOrder) return;

    try {
      if (newStatus === 'PAGO') {
        // ** Chamada POST autenticada para marcar o status do pedido como PAGO
        await api.post(`/orders/${selectedOrder.id}/pago`);
      } else if (newStatus === 'EM_TRANSPORTE') {
        if (!file) { 
          // ** Exibe notificação de aviso Toast
          showToast('warn', 'Aviso', 'O PDF da Nota Fiscal é obrigatório para este status!'); 
          return; 
        }
        const formData = new FormData();
        formData.append('file', file);
        // ** Chamada POST autenticada com upload de arquivo PDF para marcar o status do pedido como EM_TRANSPORTE
        await api.post(`/orders/${selectedOrder.id}/enviado`, formData, {
          headers: { 'Content-Type': 'multipart/form-data' }
        });
      } else if (newStatus === 'CONCLUIDO') {
        // ** Chamada POST autenticada para marcar o status do pedido como CONCLUIDO
        await api.post(`/orders/${selectedOrder.id}/concluido`);
      }
      
      // ** Exibe notificação de sucesso estilizada Toast
      showToast('success', 'Sucesso', 'Pedido atualizado com sucesso e notificação enviada!');
      fetchOrders();
      setSelectedOrder(null);
      setOrderDetail(null);
      setFile(null);
    } catch (err) {
      // ** Notificação de erro estilizada Toast
      showToast('error', 'Erro', 'Erro ao processar alteração do status.');
    }
  };

  // ** Pesquisa unificada por código do pedido (ID), status ou e-mail do cliente (com verificações de segurança contra valores nulos)
  const filteredOrders = Array.isArray(orders) ? orders.filter(o => {
    const orderId = o.id ? o.id.toString() : '';
    const statusVal = o.status || '';
    const statusDesc = getStatusDescricao(statusVal) || '';
    const emailVal = o.user?.email || '';

    return orderId.includes(searchTerm) || 
           statusVal.toLowerCase().includes(searchTerm.toLowerCase()) ||
           statusDesc.toLowerCase().includes(searchTerm.toLowerCase()) ||
           emailVal.toLowerCase().includes(searchTerm.toLowerCase());
  }) : [];

  return (
    <div className="orders-tab-list">
      {/* ** Validação defensiva ao iterar sobre a lista de pedidos filtrados */}
      {Array.isArray(filteredOrders) && filteredOrders.map(order => (
        <div key={order.id} className="order-horizontal-card">
          <div className="order-left-info" style={{ display: 'flex', alignItems: 'center', gap: '15px', flexWrap: 'wrap' }}>
            {/* ** Código identificador do pedido destacado na esquerda */}
            <strong>Pedido #{order.id}</strong>
            {/* ** E-mail do cliente exposto no início para identificação */}
            {order.user && <span className="order-user-email" style={{ color: '#4b5563', fontSize: '14px' }}>- Cliente: {order.user.email}</span>}
            <span className="order-date-label" style={{ color: '#6b7280', fontSize: '13px' }}> - Realizado em: {order.data ? new Date(order.data).toLocaleDateString() : ''}</span>
            <span className="order-price-label"> - {order.total ? order.total.toLocaleString('pt-BR', {style: 'currency', currency: 'BRL'}) : ''}</span>
          </div>
          <div className="order-right-actions" style={{ display: 'flex', gap: '12px', alignItems: 'center' }}>
            <span className={`order-status-tag ${(order.status || '').toLowerCase()}`}>{getStatusDescricao(order.status)}</span>
            <button className="btn-open-process" onClick={() => handleProcessClick(order)}>Processar</button>
          </div>
        </div>
      ))}

      {/* ** Modal centralizado que ofusca o fundo para alteração do status e envio de anexos */}
      {selectedOrder && (
        <div className="admin-custom-modal-overlay">
          <div className="admin-small-modal-box" style={{ maxWidth: '500px' }}>
            <h3>Processamento do Pedido #{selectedOrder.id}</h3>
            
            {/* ** Detalhes completos do pedido carregados dinamicamente no Modal */}
            {loadingDetail ? (
              <div style={{ padding: '20px 0', textAlign: 'center', color: '#64748b' }}>Carregando detalhes...</div>
            ) : orderDetail ? (
              <div className="order-modal-details-container" style={{ margin: '15px 0', padding: '12px', background: '#f8fafc', borderRadius: '6px', fontSize: '14px', border: '1px solid #e2e8f0' }}>
                <p style={{ margin: '4px 0' }}><strong>Cliente:</strong> {orderDetail.user?.displayName} ({orderDetail.user?.email})</p>
                <p style={{ margin: '4px 0' }}><strong>Pagamento:</strong> {orderDetail.paymentMethod}</p>
                <p style={{ margin: '4px 0' }}><strong>Itens do Pedido:</strong></p>
                <ul style={{ margin: '4px 0', paddingLeft: '20px', maxHeight: '100px', overflowY: 'auto' }}>
                  {orderDetail.items?.map((item: any) => (
                    <li key={item.id} style={{ color: '#475569' }}>
                      {item.product?.name || `Produto ID #${item.productId}`} (x{item.quantity}) - {item.unit_price?.toLocaleString('pt-BR', {style: 'currency', currency: 'BRL'})}
                    </li>
                  ))}
                </ul>
              </div>
            ) : null}

            <div className="modal-form-row">
              <label>Alterar Situação:</label>
              <select value={newStatus} onChange={(e) => setNewStatus(e.target.value)} className="modal-select-field">
                <option value="AGUARDANDO_PAGAMENTO">Aguardando Pagamento</option>
                <option value="PAGO">Pago</option>
                <option value="EM_TRANSPORTE">Em Transporte</option>
                <option value="CONCLUIDO">Concluído</option>
              </select>
            </div>

            {newStatus === 'EM_TRANSPORTE' && (
              <div className="modal-form-row file-upload-wrapper" style={{ display: 'flex', flexDirection: 'column', gap: '8px' }}>
                {/* ** Upload da Nota Fiscal estilizado de forma premium e elegante */}
                <label style={{ fontWeight: '600', color: '#374151' }}>📎 Anexar Nota Fiscal (PDF):</label>
                <div className="custom-file-input-wrapper" style={{ position: 'relative', display: 'inline-block' }}>
                  <label 
                    htmlFor="nf-file-upload" 
                    className="custom-file-upload-btn"
                    style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: '8px',
                      padding: '10px 16px',
                      backgroundColor: '#f3f4f6',
                      border: '1px dashed #d1d5db',
                      borderRadius: '6px',
                      cursor: 'pointer',
                      fontSize: '14px',
                      color: '#4b5563',
                      fontWeight: '500',
                      transition: 'all 0.2s'
                    }}
                  >
                    <i className="pi pi-upload" style={{ color: '#6b7280' }}></i>
                    {file ? file.name : "Escolher arquivo PDF..."}
                  </label>
                  <input 
                    id="nf-file-upload"
                    type="file" 
                    accept=".pdf" 
                    onChange={(e) => setFile(e.target.files ? e.target.files[0] : null)} 
                    style={{ display: 'none' }}
                  />
                </div>
              </div>
            )}

            <div className="modal-footer-buttons">
              <button className="btn-modal-cancel" onClick={() => { setSelectedOrder(null); setOrderDetail(null); setFile(null); }}>Cancelar</button>
              <button className="btn-modal-save" onClick={handleSaveChanges}>Salvar Alterações</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};