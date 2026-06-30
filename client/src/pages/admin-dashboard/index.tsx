import { api } from '@/lib/axios';
import React, { useState, useEffect, useRef } from 'react';
import { Toast } from 'primereact/toast'; 
import { AdminOrdersTab } from './tabs/AdminOrdersTab';
import { AdminUsersTab } from './tabs/AdminUsersTab';
import './styles.css';

export const AdminDashboardPage: React.FC = () => {
  const [activeTab, setActiveTab] = useState<'pedidos' | 'usuarios'>('pedidos');
  
  const [searchTerm, setSearchTerm] = useState('');
  
  const toast = useRef<Toast>(null);

  const showToast = (severity: 'success' | 'info' | 'warn' | 'error', summary: string, detail: string) => {
    toast.current?.show({ severity, summary, detail, life: 3000 });
  };

  // Estado dos totalizadores reais vindos da API
  const [summary, setSummary] = useState({
    AGUARDANDO_PAGAMENTO: 0,
    PAGO: 0,
    EM_TRANSPORTE: 0,
    CONCLUIDO: 0
  });

  // Estado para carregar dinamicamente o histórico real de atividades e logs do banco de dados
  const [recentLogs, setRecentLogs] = useState<any[]>([]);

  useEffect(() => {
    // Busca os totalizadores 
    api.get('/orders/dashboard/summary')
      .then(res => setSummary(res.data))
      .catch(err => console.error("Erro ao carregar sumário do dashboard", err));

    // Busca dinamicamente os logs 
    api.get('/order-logs')
      .then(res => setRecentLogs(res.data))
      .catch(err => console.error("Erro ao carregar logs de auditoria", err));
  }, []);

  return (
    <div className="admin-dashboard-container">
      <Toast ref={toast} />
      <h2>Painel Administrativo</h2>

      {/* Barra de pesquisa */}
      <div className="search-bar-container">
        <input 
          type="text" 
          placeholder="Pesquisar por cliente, código do pedido, e-mail ou status..." 
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          className="global-search-input"
        />
      </div>

      <div className="dashboard-counters-grid">
        <div className="counter-card yellow">
          <span>Aguardando Pgto</span>
          <strong>{summary.AGUARDANDO_PAGAMENTO}</strong>
        </div>
        <div className="counter-card green">
          <span>Aprovados (Pago)</span>
          <strong>{summary.PAGO}</strong>
        </div>
        <div className="counter-card blue">
          <span>Em Transporte</span>
          <strong>{summary.EM_TRANSPORTE}</strong>
        </div>
        <div className="counter-card gray">
          <span>Concluídos</span>
          <strong>{summary.CONCLUIDO}</strong>
        </div>
      </div>

      {/* Sub-abas */}
      <div className="admin-categories-tabs">
        <button 
          className={`tab-item ${activeTab === 'pedidos' ? 'active' : ''}`}
          onClick={() => setActiveTab('pedidos')}
        >
          🗒️ Módulo de Pedidos
        </button>
        <button 
          className={`tab-item ${activeTab === 'usuarios' ? 'active' : ''}`}
          onClick={() => setActiveTab('usuarios')}
        >
          👥 Módulo de Usuários
        </button>
      </div>

      {/* Para que as sub-abas possam emitir notificações */}
      <div className="tab-content-wrapper">
        {activeTab === 'pedidos' ? (
          <AdminOrdersTab searchTerm={searchTerm} showToast={showToast} />
        ) : (
          <AdminUsersTab searchTerm={searchTerm} showToast={showToast} />
        )}
      </div>

      <hr className="section-divider" />

      {/* Histórico de Logs*/}
      <div className="recent-activity-logs">
        <h3>📜 Histórico de Alterações de Status e Logs</h3>
        <div className="logs-list">
          {/* Renderizando todos os logs carregados do banco de dados */}
          {Array.isArray(recentLogs) && recentLogs.map(log => (
            <div key={log.id} className="log-row">
              <span className="log-order-id">Pedido #{log.orderId || ''}</span>
              <span className="log-text">{log.description || ''}</span>
              <span className="log-date">{log.data ? new Date(log.data).toLocaleString('pt-BR') : ''}</span>
            </div>
          ))}
          {(!Array.isArray(recentLogs) || recentLogs.length === 0) && <div style={{ padding: '12px', textAlign: 'center', color: '#64748b' }}>Nenhum log registrado ainda.</div>}
        </div>
      </div>
    </div>
  );
};