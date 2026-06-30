import React from 'react';
import './styles.css';

interface TimelineProps {
  currentStatus: string;
}

export const OrderStatusTimeline: React.FC<TimelineProps> = ({ currentStatus }) => {
  // Mapeamento das etapas oficiais do e-commerce
  const steps = [
    { key: 'AGUARDANDO_PAGAMENTO', label: 'Pedido Realizado' },
    { key: 'PAGO', label: 'Pagamento Confirmado' },
    { key: 'EM_TRANSPORTE', label: 'Em Transporte' },
    { key: 'CONCLUIDO', label: 'Entregue' }
  ];

  // Acha em qual posição do fluxo o pedido está atualmente
  const currentStepIndex = steps.findIndex(step => step.key === currentStatus);

  return (
    <div className="timeline-container">
      <div className="timeline-progress-bar">
        {steps.map((step, index) => {
          let stepClass = 'timeline-step';
          if (index < currentStepIndex) {
            stepClass += ' completed'; // Etapas passadas ficam verdes
          } else if (index === currentStepIndex) {
            stepClass += ' active';    // Etapa atual fica azul em destaque
          } else {
            stepClass += ' pending';   // Etapas futuras ficam cinzas
          }

          return (
            <div key={step.key} className={stepClass}>
              <div className="step-bullet">
                {index < currentStepIndex ? '✓' : index + 1}
              </div>
              <div className="step-label-container">
                <span className="step-label">{step.label}</span>
              </div>
              {index < steps.length - 1 && <div className="step-line" />}
            </div>
          );
        })}
      </div>
    </div>
  );
};