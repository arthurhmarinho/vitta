export type CatalogExercise = { id: string; name: string; muscle_group: string };
export type ExerciseMatch = { key: string; match_id: string | null; suggestion_ids: string[] };

const STOP = new Set(["a", "o", "as", "os", "de", "do", "da", "no", "na", "nos", "nas", "em", "com", "c", "e", "para", "ao"]);
const SYNONYMS: Record<string, string> = {
  inc: "inclinado", incl: "inclinado", inclinada: "inclinado", dec: "declinado", declinada: "declinado",
  halter: "haltere", hbl: "haltere", dumbbell: "haltere", maq: "maquina", aparelho: "maquina",
  cabo: "polia", cross: "polia", tricep: "triceps", bicep: "biceps", pux: "puxada", puxador: "puxada",
  extensor: "extensora", flexor: "flexora", des: "desenvolvimento", desenv: "desenvolvimento",
  elev: "elevacao", lat: "lateral", agacho: "agachamento", agach: "agachamento", panturrilhas: "panturrilha",
};

export function exerciseKey(name: string): string {
  const tokens = name
    .normalize("NFD").replace(/[\u0300-\u036f]/g, "").toLowerCase()
    .replace(/[^a-z0-9]+/g, " ").trim().split(" ")
    .filter((token) => token && !STOP.has(token))
    .map((token) => SYNONYMS[token] ?? token)
    .map((token) => (token.length > 4 && token.endsWith("s") && !token.endsWith("ps") ? token.slice(0, -1) : token))
    .map((token) => SYNONYMS[token] ?? token);
  return Array.from(new Set(tokens)).sort().join(" ");
}

// Apelido comum -> nome no catálogo global. Só entradas sem ambiguidade.
const ALIASES: Record<string, string> = {
  "supino": "Supino reto", "supino reto barra": "Supino reto", "supino barra": "Supino reto",
  "supino halteres": "Supino reto com halteres", "supino inclinado barra": "Supino inclinado",
  "agachamento": "Agachamento livre", "agachamento barra": "Agachamento livre", "agachamento smith": "Agachamento no Smith",
  "búlgaro": "Agachamento búlgaro", "hack": "Agachamento hack", "leg": "Leg press", "legpress": "Leg press",
  "leg 45": "Leg press 45°", "extensora": "Cadeira extensora", "flexora": "Mesa flexora", "flexora deitado": "Mesa flexora",
  "flexora sentado": "Cadeira flexora", "abdutora": "Cadeira abdutora", "adutora": "Cadeira adutora",
  "panturrilha": "Panturrilha em pé", "hip thrust": "Elevação pélvica", "terra": "Levantamento terra", "deadlift": "Levantamento terra",
  "puxada": "Puxada frente", "puxada alta": "Puxada frente", "puxada frontal": "Puxada frente", "pulley frente": "Puxada frente",
  "pulley costas": "Puxada frente", "puxada triângulo": "Puxada com triângulo", "remada sentada": "Remada baixa",
  "remada serrote": "Remada unilateral", "serrote": "Remada unilateral", "cavalinho": "Remada cavalinho", "pull down": "Pulldown",
  "voador": "Crucifixo máquina", "pec fly": "Crucifixo máquina", "peck deck": "Crucifixo máquina", "pec deck": "Crucifixo máquina", "crucifixo": "Crucifixo com halteres",
  "cross over": "Crossover", "crossover polia": "Crossover", "voador inverso": "Crucifixo inverso", "peck deck inverso": "Crucifixo inverso",
  "desenvolvimento": "Desenvolvimento com halteres", "desenvolvimento barra": "Desenvolvimento militar",
  "elevação lateral halteres": "Elevação lateral", "elevação frontal halteres": "Elevação frontal",
  "rosca direta barra": "Rosca direta", "martelo": "Rosca martelo", "rosca martelo halteres": "Rosca martelo",
  "scott": "Rosca scott", "tríceps polia corda": "Tríceps corda", "tríceps pulley": "Tríceps barra", "tríceps polia": "Tríceps barra",
  "tríceps barra polia": "Tríceps barra", "francês": "Tríceps francês", "prancha": "Prancha isométrica",
  "abdominal": "Abdominal supra", "flexão": "Flexão de braço", "barra": "Barra fixa",
};
const ALIAS_KEYS = new Map(Object.entries(ALIASES).map(([alias, name]) => [exerciseKey(alias), exerciseKey(name)]));

function similarTokens(a: string, b: string): boolean {
  if (a === b) return true;
  if (Math.min(a.length, b.length) < 5 || Math.abs(a.length - b.length) > 1) return false;
  let i = 0;
  while (i < Math.min(a.length, b.length) && a[i] === b[i]) i += 1;
  const [x, y] = [a.slice(i), b.slice(i)];
  // Uma troca, uma falta/sobra ou duas letras vizinhas invertidas.
  return x.slice(1) === y.slice(1) || x === y.slice(1) || x.slice(1) === y ||
    (x[0] === y[1] && x[1] === y[0] && x.slice(2) === y.slice(2));
}

/** `catalog` em ordem de prioridade: em nomes repetidos vence o primeiro. */
export function matchExercise(rawName: string, catalog: CatalogExercise[]): ExerciseMatch {
  const key = exerciseKey(rawName);
  const entries = catalog.map((exercise) => ({ id: exercise.id, key: exerciseKey(exercise.name) }));
  const exact = entries.find((entry) => entry.key === key) ?? entries.find((entry) => entry.key === ALIAS_KEYS.get(key));
  if (exact) return { key, match_id: exact.id, suggestion_ids: [] };

  const tokens = key.split(" ");
  const suggestion_ids = entries
    .map((entry) => {
      const other = entry.key.split(" ");
      const common = tokens.filter((token) => other.some((candidate) => similarTokens(token, candidate))).length;
      return { id: entry.id, score: (2 * common) / (tokens.length + other.length) };
    })
    .filter((entry) => entry.score >= 0.5)
    .sort((a, b) => b.score - a.score)
    .slice(0, 3)
    .map((entry) => entry.id);
  return { key, match_id: null, suggestion_ids };
}
