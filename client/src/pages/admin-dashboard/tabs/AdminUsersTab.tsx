import React, { useEffect, useState } from 'react';
// ** Importando a instância configurada do axios com autenticação
import { api } from '@/lib/axios';
import { useAuth } from '@/context/hooks/use-auth'; // ** Importando useAuth para obter o usuário logado e evitar auto-bloqueio

interface Authority { 
  id: number; 
  authority: string; 
}

interface User {
  id: number;
  username: string;
  displayName: string;
  email: string;
  active: boolean;
  userAuthorities: Authority[];
}

interface TabProps { 
  searchTerm: string; 
  // ** Recebendo a função showToast do componente pai para notificações bonitas do PrimeReact
  showToast: (severity: 'success' | 'info' | 'warn' | 'error', summary: string, detail: string) => void;
}

export const AdminUsersTab: React.FC<TabProps> = ({ searchTerm, showToast }) => {
  const [users, setUsers] = useState<User[]>([]);
  const { authenticatedUser } = useAuth(); // ** Obtendo dados do usuário atualmente autenticado para evitar auto-bloqueio

  const fetchUsers = async () => {
    try {
      // ** Faz a requisição autenticada para listar todos os usuários
      const response = await api.get('/users');
      setUsers(response.data);
    } catch (error) {
      console.error('Erro ao buscar usuários:', error);
    }
  };

  useEffect(() => {
    fetchUsers();
  }, []);

  const handleToggleActive = async (id: number) => {
    try {
      // ** Chamada PUT autenticada para ativar/inativar o usuário
      await api.put(`/users/${id}/toggle-active`);
      // ** Exibe notificação estilizada Toast ao invés de alert nativo do navegador
      showToast('success', 'Sucesso', 'Status do usuário atualizado!');
      fetchUsers();
    } catch (error) {
      // ** Notificação de erro estilizada Toast
      showToast('error', 'Erro', 'Erro ao atualizar status.');
    }
  };

  const handleChangeRole = async (id: number, newRole: string) => {
    try {
      // ** Chamada PUT autenticada para mudar a role do usuário
      await api.put(`/users/${id}/change-role?role=${newRole}`);
      // ** Notificação de sucesso estilizada Toast
      showToast('success', 'Sucesso', 'Perfil modificado com sucesso!');
      fetchUsers();
    } catch (error) {
      // ** Notificação de erro estilizada Toast
      showToast('error', 'Erro', 'Erro ao modificar o perfil.');
    }
  };

  // ** Validação defensiva caso as autoridades venham nulas ou indefinidas do banco de dados
  const getRoleString = (authorities: Authority[] | undefined | null) => {
    if (!authorities || !Array.isArray(authorities)) return 'CLIENT';
    return authorities.some(a => a.authority === 'ROLE_ADMIN') ? 'ADMIN' : 'CLIENT';
  };

  // ** Validação defensiva ao filtrar usuários para evitar TypeErrors caso algum campo venha indefinido
  const filteredUsers = Array.isArray(users) ? users.filter(u => {
    const term = (searchTerm || '').toLowerCase();
    const displayName = (u.displayName || '').toLowerCase();
    const email = (u.email || '').toLowerCase();
    const username = (u.username || '').toLowerCase();
    return displayName.includes(term) || email.includes(term) || username.includes(term);
  }) : [];

  return (
    <div className="users-tab-list">
      {/* ** Validação defensiva ao iterar sobre a lista de usuários filtrados */}
      {Array.isArray(filteredUsers) && filteredUsers.map(user => (
        <div key={user.id} className="user-horizontal-card">
          <div className="user-info-side">
            <div className="user-main-row" style={{ display: 'flex', alignItems: 'center', gap: '10px', flexWrap: 'wrap' }}>
              {/* ** Exibindo o email do usuário no início da linha conforme solicitado */}
              <span className="user-email-text" style={{ fontSize: '15px' }}><strong>{user.email}</strong></span>
              <span className="user-name-text" style={{ color: '#64748b', fontSize: '14px' }}>({user.displayName || user.username})</span>
            </div>
          </div>

          <div className="user-actions-side" style={{ display: 'flex', gap: '10px', alignItems: 'center' }}>
            {/* ** Exibe apenas o tipo de perfil do usuário (Administrador ou Cliente Comum) */}
            <span className={`user-role-badge-text ${getRoleString(user.userAuthorities) === 'ADMIN' ? 'role-admin' : 'role-client'}`} style={{
              fontSize: '13px',
              fontWeight: '600',
              padding: '4px 8px',
              borderRadius: '4px',
              backgroundColor: getRoleString(user.userAuthorities) === 'ADMIN' ? '#fee2e2' : '#f3f4f6',
              color: getRoleString(user.userAuthorities) === 'ADMIN' ? '#991b1b' : '#374151'
            }}>
              {getRoleString(user.userAuthorities) === 'ADMIN' ? 'Administrador' : 'Cliente Comum'}
            </span>

            {/* ** Botão único de alternância de status ativo/inativo colocado no final da linha. Desabilitado para o próprio usuário logado para evitar auto-bloqueio */}
            <button 
              className={`btn-user-toggle ${user.active ? 'deactivate' : 'activate'}`}
              onClick={() => handleToggleActive(user.id)}
              disabled={user.username === authenticatedUser?.username}
              title={user.username === authenticatedUser?.username ? "Você não pode inativar a si mesmo." : ""}
              style={user.username === authenticatedUser?.username ? { opacity: 0.5, cursor: 'not-allowed' } : {}}
            >
              {user.active ? 'Inativar' : 'Ativar'}
            </button>
          </div>
        </div>
      ))}
    </div>
  );
};