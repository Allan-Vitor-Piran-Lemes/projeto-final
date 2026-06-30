import React, { useState, useEffect } from 'react';
import axios from 'axios';

interface Order {
  id: number;
  status: string;
  statusDescricao: string;
  total: number;
  data: string;
}

interface TabProps { 
  searchTerm: string; 
}

export const AdminOrdersTab: React.FC<TabProps> = ({ searchTerm }) => {
  const [orders, setOrders] = useState<Order[]>([]);
  const [selectedOrder, setSelectedOrder] = useState<Order | null>(null);
  const [file, setFile] = useState<File | null>(null);
  const [newStatus, setNewStatus] = useState<string>('');

  const fetchOrders = async () => {
    try {
      const response = await axios.get('http://localhost:8080/orders');
      setOrders(response.data);
    } catch (error) {
      console.error('Erro ao listar pedidos:', error);
    }
  };

  useEffect(() => { 
    fetchOrders(); 
  }, []);

  const handleSaveChanges = async () => {
    if (!selectedOrder) return;

    try {
      if (newStatus === 'PAGO') {
        await axios.post(`http://localhost:8080/orders/${selectedOrder.id}/pago`);
      } else if (newStatus === 'EM_TRANSPORTE') {
        if (!file) { 
          alert('Aviso: O PDF da Nota Fiscal é obrigatório para este status!'); 
          return; 
        }
        const formData = new FormData();
        formData.append('file', file);
        await axios.post(`http://localhost:8080/orders/${selectedOrder.id}/enviado`, formData, {
          headers: { 'Content-Type': 'multipart/form-data' }
        });
      } else if (newStatus === 'CONCLUIDO') {
        await axios.post(`http://localhost:8080/orders/${selectedOrder.id}/concluido`);
      }
      
      alert('Pedido atualizado com sucesso e notificação disparada por e-mail!');
      fetchOrders();
      setSelectedOrder(null);
      setFile(null);
    } catch (err) {
      alert('Erro ao processar alteração.');
    }
  };

  const filteredOrders = orders.filter(o => 
    o.id.toString().includes(searchTerm) || 
    o.statusDescricao.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="orders-tab-list">
      {filteredOrders.map(order => (
        <div key={order.id} className="order-horizontal-card">
          <div className="order-left-info">
            <strong>Pedido #{order.id}</strong>
            <span className="order-date-label"> Realizado em: {new Date(order.data).toLocaleDateString()}</span>
            <span className="order-price-label"> - {order.total.toLocaleString('pt-BR', {style: 'currency', currency: 'BRL'})}</span>
          </div>
          <div className="order-right-actions">
            <span className={`order-status-tag ${order.status.toLowerCase()}`}>{order.statusDescricao}</span>
            <button className="btn-open-process" onClick={() => { setSelectedOrder(order); setNewStatus(order.status); }}>Processar</button>
          </div>
        </div>
      ))}

      {/* MODAL CENTRALIZADO MENOR */}
      {selectedOrder && (
        <div className="admin-custom-modal-overlay">
          <div className="admin-small-modal-box">
            <h3>Processamento do Pedido #{selectedOrder.id}</h3>
            
            <div className="modal-form-row">
              <label>Alterar Situação Atual:</label>
              <select value={newStatus} onChange={(e) => setNewStatus(e.target.value)} className="modal-select-field">
                <option value="AGUARDANDO_PAGAMENTO">Aguardando Pagamento</option>
                <option value="PAGO">Pago</option>
                <option value="EM_TRANSPORTE">Em Transporte</option>
                <option value="CONCLUIDO">Concluído</option>
              </select>
            </div>

            {newStatus === 'EM_TRANSPORTE' && (
              <div className="modal-form-row">
                <label>📎 Upload da Nota Fiscal (Formato .PDF):</label>
                <input type="file" accept=".pdf" onChange={(e) => setFile(e.target.files ? e.target.files[0] : null)} />
              </div>
            )}

            <div className="modal-footer-buttons">
              <button className="btn-modal-cancel" onClick={() => { setSelectedOrder(null); setFile(null); }}>Cancelar</button>
              <button className="btn-modal-save" onClick={handleSaveChanges}>Salvar Alterações</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};