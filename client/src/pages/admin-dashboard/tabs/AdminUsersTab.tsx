import React, { useEffect, useState } from 'react';
import axios from 'axios'; // <-- Corrigido aqui!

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
}

export const AdminUsersTab: React.FC<TabProps> = ({ searchTerm }) => {
  const [users, setUsers] = useState<User[]>([]);

  const fetchUsers = async () => {
    try {
      const response = await axios.get('http://localhost:8080/users');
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
      await axios.put(`http://localhost:8080/users/${id}/toggle-active`);
      alert('Status do usuário atualizado!');
      fetchUsers();
    } catch (error) {
      alert('Erro ao atualizar status.');
    }
  };

  const handleChangeRole = async (id: number, newRole: string) => {
    try {
      await axios.put(`http://localhost:8080/users/${id}/change-role?role=${newRole}`);
      alert('Perfil modificado com sucesso!');
      fetchUsers();
    } catch (error) {
      alert('Erro ao modificar o perfil.');
    }
  };

  const getRoleString = (authorities: Authority[]) => {
    return authorities.some(a => a.authority === 'ROLE_ADMIN') ? 'ADMIN' : 'CLIENT';
  };

  const filteredUsers = users.filter(u => 
    u.displayName?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    u.email?.toLowerCase().includes(searchTerm.toLowerCase()) ||
    u.username?.toLowerCase().includes(searchTerm.toLowerCase())
  );

  return (
    <div className="users-tab-list">
      {filteredUsers.map(user => (
        <div key={user.id} className="user-horizontal-card">
          <div className="user-info-side">
            <div className="user-main-row">
              <strong>{user.displayName || user.username}</strong>
              <span className={`user-badge ${user.active ? 'active' : 'inactive'}`}>
                {user.active ? 'Ativo' : 'Inativo'}
              </span>
            </div>
            <span className="user-email-text">{user.email}</span>
          </div>

          <div className="user-actions-side">
            <select 
              value={getRoleString(user.userAuthorities)} 
              onChange={(e) => handleChangeRole(user.id, e.target.value)}
              className="role-dropdown-select"
            >
              <option value="CLIENT">Cliente Comum</option>
              <option value="ADMIN">Administrador</option>
            </select>

            <button 
              className={`btn-user-toggle ${user.active ? 'deactivate' : 'activate'}`}
              onClick={() => handleToggleActive(user.id)}
            >
              {user.active ? 'Inativar Conta' : 'Ativar Conta'}
            </button>
          </div>
        </div>
      ))}
    </div>
  );
};