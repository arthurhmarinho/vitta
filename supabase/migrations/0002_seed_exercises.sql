-- Vitta — Fase 0: Seed idempotente dos 24 exercícios base globais (coach_id IS NULL)

insert into public.exercises (coach_id, name, muscle_group, equipment, notes)
values
  -- Pernas (8)
  (null, 'Agachamento livre', 'Pernas', 'Barra', 'Agachamento completo mantendo coluna neutra e joelhos alinhados.'),
  (null, 'Leg press', 'Pernas', 'Máquina', 'Amplitude controlada sem tirar a lombar do apoio.'),
  (null, 'Stiff', 'Pernas', 'Barra', 'Ênfase em posteriores de coxa com barra próxima ao corpo.'),
  (null, 'Cadeira extensora', 'Pernas', 'Máquina', 'Extensão controlada com breve pausa no topo.'),
  (null, 'Mesa flexora', 'Pernas', 'Máquina', 'Flexão de joelhos mantendo quadril estável no banco.'),
  (null, 'Afundo', 'Pernas', 'Halteres', 'Passada firme com tronco ereto e descida controlada.'),
  (null, 'Elevação pélvica', 'Pernas', 'Barra', 'Contração máxima de glúteos no topo sem hiperestender a lombar.'),
  (null, 'Panturrilha em pé', 'Pernas', 'Máquina', 'Amplitude máxima com pausa embaixo e no topo.'),

  -- Peito (3)
  (null, 'Supino reto', 'Peito', 'Barra', 'Escápulas retraídas, pés firmes no chão e descida controlada.'),
  (null, 'Supino inclinado com halteres', 'Peito', 'Halteres', 'Banco inclinado em 30° a 45° com foco no feixe clavicular.'),
  (null, 'Crucifixo máquina', 'Peito', 'Máquina', 'Adução horizontal controlando a fase excêntrica.'),

  -- Costas (4)
  (null, 'Puxada frente', 'Costas', 'Cabo', 'Puxar até a linha da clavícula evitando balanço do tronco.'),
  (null, 'Remada curvada', 'Costas', 'Barra', 'Tronco inclinado com coluna firme e cotovelos próximos ao corpo.'),
  (null, 'Remada baixa', 'Costas', 'Cabo', 'Puxar em direção ao umbigo mantendo ombros relaxados.'),
  (null, 'Levantamento terra', 'Costas', 'Barra', 'Setup firme, barra rente às canelas e extensão simultânea.'),

  -- Ombros (3)
  (null, 'Desenvolvimento com halteres', 'Ombros', 'Halteres', 'Subida vertical sem arquear excessivamente a lombar.'),
  (null, 'Elevação lateral', 'Ombros', 'Halteres', 'Subir até a altura dos ombros com leve flexão de cotovelos.'),
  (null, 'Face pull', 'Ombros', 'Cabo', 'Puxar a corda em direção à testa com rotação externa.'),

  -- Braços (4)
  (null, 'Rosca direta', 'Braços', 'Barra', 'Cotovelos fixos ao lado do tronco sem impulso.'),
  (null, 'Rosca martelo', 'Braços', 'Halteres', 'Pegada neutra com foco em braquial e antebraço.'),
  (null, 'Tríceps corda', 'Braços', 'Cabo', 'Estender completamente abrindo a corda no final.'),
  (null, 'Tríceps testa', 'Braços', 'Barra', 'Flexão de cotovelo controlada mantendo braços estáveis.'),

  -- Core (2)
  (null, 'Prancha isométrica', 'Core', 'Peso corporal', 'Corpo alinhado, abdômen e glúteos contraídos.'),
  (null, 'Abdominal infra', 'Core', 'Peso corporal', 'Elevação controlada do quadril evitando compensar com a lombar.')
on conflict (lower(name)) where coach_id is null do nothing;
