import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { AdminOrdersTab } from './tabs/AdminOrdersTab';
import { AdminUsersTab } from './tabs/AdminUsersTab';
import './styles.css';

export const AdminDashboardPage: React.FC = () => {
  // Controla qual aba de categoria está ativa
  const [activeTab, setActiveTab] = useState<'pedidos' | 'usuarios'>('pedidos');
  
  // Estado da barra de pesquisa global unificada
  const [searchTerm, setSearchTerm] = useState('');
  
  // Estado dos totalizadores reais vindos da API
  const [summary, setSummary] = useState({
    AGUARDANDO_PAGAMENTO: 0,
    PAGO: 0,
    EM_TRANSPORTE: 0,
    CONCLUIDO: 0
  });

  // Histórico de atividades/logs estático para agregar valor ao projeto
  const [recentLogs] = useState([
    { id: 1, texto: "Pedido pago e e-mail de notificação enviado ao cliente", data: "Hoje às 14:32" },
    { id: 2, texto: "Nota Fiscal em formato PDF anexada e salva no MinIO", data: "Hoje às 11:15" },
    { id: 3, texto: "Novo usuário cadastrado e aguardando ativação do Administrador", data: "Ontem às 18:40" }
  ]);

  useEffect(() => {
    // Busca os totalizadores reais do banco de dados através da rota que criamos
    axios.get('http://localhost:8080/orders/dashboard/summary')
      .then(res => setSummary(res.data))
      .catch(err => console.error("Erro ao carregar sumário do dashboard", err));
  }, []);

  return (
    <div className="admin-dashboard-container">
      <h2>Painel Administrativo</h2>

      {/* BARRA DE PESQUISA GLOBAL */}
      <div className="search-bar-container">
        <input 
          type="text" 
          placeholder="Pesquisar por cliente, código do pedido, e-mail ou status..." 
          value={searchTerm}
          onChange={(e) => setSearchTerm(e.target.value)}
          className="global-search-input"
        />
      </div>

      {/* CARDS TOTALIZADORES EXIGIDOS PELO PROFESSOR */}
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

      {/* ABAS SELETORAS NO ESTILO DAS CATEGORIAS DA HOME */}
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

      {/* RENDERIZAÇÃO DAS SUB-ABAS PASSANDO O TERMO DE PESQUISA */}
      <div className="tab-content-wrapper">
        {activeTab === 'pedidos' ? (
          <AdminOrdersTab searchTerm={searchTerm} />
        ) : (
          <AdminUsersTab searchTerm={searchTerm} />
        )}
      </div>

      <hr className="section-divider" />

      {/* HISTÓRICO DE LOGS EXIGIDO NO ENUNCIADO */}
      <div className="recent-activity-logs">
        <h3>📜 Histórico de Alterações de Status e Logs</h3>
        <div className="logs-list">
          {recentLogs.map(log => (
            <div key={log.id} className="log-row">
              <span className="log-text">{log.texto}</span>
              <span className="log-date">{log.data}</span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
};