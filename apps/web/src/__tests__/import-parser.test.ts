import { readFileSync } from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";
import { exerciseKey as k, matchExercise as m } from "@/lib/import/match-exercise";
import { parseWorkoutText as p } from "@/lib/import/parse-workout-text";

const T = "2026-12-22";
const migration = (name: string) =>
  readFileSync(path.resolve(__dirname, "../../../../supabase/migrations", name), "utf8");
const cat = [
  ...migration("0002_seed_exercises.sql").matchAll(/\(null, '([^']+)', '([^']+)'/g),
  ...migration("0004_import_history.sql").matchAll(/^\s+\('([^']+)', '([^']+)', '/gm),
].map((x) => ({ id: x[1], name: x[1], muscle_group: x[2] }));

const eq = (label: string, actual: unknown, expected: unknown) =>
  it(label, () => expect(actual).toEqual(expected));

describe("leitor de treinos", () => {
  eq("chaves únicas no catálogo", [cat.length, new Set(cat.map((c) => k(c.name))).size], [68, 68]);
  const L=(s: string)=>{const r=p('12/11/2025\n'+s,T).sessions[0]?.exercises.map(e=>[e.raw_name,...e.sets.map(x=>[x.load_kg,x.reps,x.rpe])]);return r};
  const c=(s: string,...e: unknown[])=>eq(s,L(s),e);
  c('Supino reto 3x10 40kg PSE 8',['Supino reto',[40,10,8],[40,10,8],[40,10,8]]);
  c('Supino reto - 40kg - pse 8',['Supino reto',[40,0,8]]);
  c('Supino reto 40 pse 8',['Supino reto',[40,0,8]]);
  c('1) Leg press 45 4x12 120 kg rpe: 9',['Leg press 45',...Array(4).fill([120,12,9])]);
  c('Leg press 45: 180kg (PSE 9)',['Leg press 45',[180,0,9]]);
  c('Rosca direta 3x12/10/8 20/22,5/25kg pse 7/8/9',['Rosca direta',[20,12,7],[22.5,10,8],[25,8,9]]);
  c('Rosca direta 40kg x 10, 45kg x 8 @9',['Rosca direta',[40,10,9],[45,8,9]]);
  c('Stiff 3x10x60 PSE 8',['Stiff',[60,10,8],[60,10,8],[60,10,8]]);
  c('Stiff 3x10x60kg PSE 8',['Stiff',[60,10,8],[60,10,8],[60,10,8]]);
  c('Stiff 1x12 40kg 1x10 45kg',['Stiff',[40,12,null],[45,10,null]]);
  c('Stiff 3 séries de 12 com 30kg',['Stiff',...Array(3).fill([30,12,null])]);
  c('Stiff 3x40kg pse 7',['Stiff',...Array(3).fill([40,0,7])]);
  c('Stiff 3x8-12 40kg',['Stiff',...Array(3).fill([40,8,null])]);
  c('*Supino reto*\n40kg 12 reps PSE 7\n45kg 10 reps PSE 8',['Supino reto',[40,12,7],[45,10,8]]);
  c('Supino reto\n3x10\n40kg\npse 8',['Supino reto',[40,10,8],[40,10,8],[40,10,8]]);
  c('Abdominal supra 3x20 peso corporal',['Abdominal supra',...Array(3).fill([0,20,null])]);
  c('Cadeira extensora 100lb 3x10',['Cadeira extensora',...Array(3).fill([45.36,10,null])]);
  c('Supino carga: 40 pse: 8,5',['Supino',[40,0,9]]);
  eq('pse 12',[L('Supino 40kg pse 12'),p('12/11\nSupino 40kg pse 12',T).issues.length],[undefined,1]);
  c('Supino reto\n40kg\n3x10\npse 8',['Supino reto',[40,10,8],[40,10,8],[40,10,8]]);
  eq('sem carga',p('12/11\nPrancha 3x30 pse 7',T).issues.length,1);
  c('40kg supino reto',['supino reto',[40,0,null]]);
  c('Agachamento livre 3x10 60kg PSE 8 dor no joelho',['Agachamento livre',...Array(3).fill([60,10,8])]);
  c('Triceps corda 25kg/pse8',['Triceps corda',[25,0,8]]);
  c('Puxada frente = 60 / PSE 8',['Puxada frente',[60,0,8]]);
  c('Remada curvada 4 x 10 / 50 kg / PSE: 9',['Remada curvada',...Array(4).fill([50,10,9])]);
  eq('número solto avisa',p('12/11\nRosca direta (30kg) - 8',T).issues.length,1);
  eq('nota sem parêntese',p('12/11\nLeg press 200kg 4x10 pse 9 (subir carga)',T).sessions[0].exercises[0].sets[0].notes,'subir carga');
  eq('nota',p('12/11\nStiff 3x10 60kg PSE 8 dor no joelho',T).sessions[0].exercises[0].sets[0].notes,'dor no joelho');
  const S=(s: string)=>p(s,T).sessions.map(x=>[x.date,x.title,x.sender,x.exercises.length]);
  eq('ios',S('[12/11/2025, 19:32:10] Arthur: Treino A\nSupino 40kg pse 8\n[12/11/2025, 19:40:10] Arthur: Stiff 40kg'),[['2025-11-12','Treino A','Arthur',2]]);
  eq('web',S('[19:32, 12/11/2025] Arthur: Treino A\nSupino 40kg'),[['2025-11-12','Treino A','Arthur',1]]);
  eq('android',S('12/11/2025 19:32 - As mensagens são protegidas\n12/11/2025 19:32 - Arthur: Supino 40kg\n13/11/2025 08:00 - Arthur: <Mídia oculta>\n13/11/2025 08:00 - Arthur: Stiff 40kg'),[['2025-11-12','Treino importado','Arthur',1],['2025-11-13','Treino importado','Arthur',1]]);
  eq('2 pessoas',S('[12/11 19:32] Arthur: Supino 40kg\n[12/11 19:33] Bia: Supino 20kg'),[['2026-11-12','Treino importado','Arthur',1],['2026-11-12','Treino importado','Bia',1]]);
  eq('data no corpo vence',S('[15/11/2025, 10:00:00] A: 12/11 - Treino B\nStiff 40kg'),[['2025-11-12','Treino B','A',1]]);
  eq('titulo+data',S('Treino A - 12/11/25\nStiff 40kg\n\nTreino B 14/11/25 (sexta)\nStiff 50kg'),[['2025-11-12','Treino A',null,1],['2025-11-14','Treino B (sexta)',null,1]].map((x,i)=>i?[x[0],'Treino B',x[2],x[3]]:x));
  eq('virada do ano',S('30/12\nStiff 40kg'),[['2025-12-30','Treino importado',null,1]]);
  eq('extenso',S('Segunda, 12 de novembro de 2025\nPeito e tríceps\nSupino 40kg'),[['2025-11-12','Peito e tríceps',null,1]]);
  eq('dois no dia',S('12/11/2025\nTreino A\nStiff 40kg\nTreino B\nSupino 40kg'),[['2025-11-12','Treino A',null,1],['2025-11-12','Treino B',null,1]]);
  eq('sem data',[S('Stiff 40kg'),p('Stiff 40kg',T).issues.length],[[],1]);
  eq('futuro',[S('01/01/2027\nStiff 40kg'),p('01/01/2027\nStiff 40kg',T).issues.length],[[],2]);
  eq('31/02',S('31/02/2025\nStiff 40kg'),[]);
  eq('conversa',[S('12/11/2025\nBora treinar!\nStiff 40kg'),p('12/11/2025\nBora treinar!\nStiff 40kg',T).issues.length],[[['2025-11-12','Treino importado',null,1]],1]);
  const M=(n: string,e: string|null,s?: string)=>{const r=m(n,cat);eq('match '+n,[r.match_id,...(s?[r.suggestion_ids.includes(s)]:[])],[e,...(s?[true]:[])])};
  M('SUPINO RETO','Supino reto');M('supino reto c/ halteres','Supino reto com halteres');M('Supino inc. halter','Supino inclinado com halteres');M('Triceps na corda','Tríceps corda');
  M('extensora','Cadeira extensora');M('Leg 45','Leg press 45°');M('Leg press 45','Leg press 45°');M('Elevações laterais',null,'Elevação lateral');M('Supno reto',null,'Supino reto');M('Supino reto no smith',null,'Supino reto');M('Puxador frente','Puxada frente');M('Xyz',null);M('Biceps',null);

  // Formato "nome: séries/reps" com um par PSE/Carga por série (dados inventados).
  const week = [
    "07/12:", "**Segunda**: Peito e ombros", "=============",
    "Supino reto: 3/8", "PSE: 3", "Carga: 22kg", "", "PSE: 6", "Carga: 34kg", "", "PSE: 9", "Carga: 36.5",
    "--------------------", "--------------------",
    "Pec Fly: 3/10", "PSE: 5", "Carga: 30kg (total)",
    "Quarta:", "*Quarta*", "Leg press 45°: 3/8", "PSE: 4", "Carga: 60kg",
    "Sábado (foi o treino de sexta):", "**Sexta**", "Costas e tríceps:", "=============",
    "Puxador: 3/8", "PSE: 5", "Carga: 31.5kg",
  ].join("\n");
  eq(
    "séries/reps com PSE e carga por série",
    p(week, T).sessions.map((x) => [
      x.date,
      x.title,
      ...x.exercises.map((e) => [e.raw_name, ...e.sets.map((set) => [set.load_kg, set.reps, set.rpe])]),
    ]),
    [
      ["2026-12-07", "Peito e ombros",
        ["Supino reto", [22, 8, 3], [34, 8, 6], [36.5, 8, 9]],
        ["Pec Fly", [30, 10, 5], [30, 10, 5], [30, 10, 5]]],
      ["2026-12-09", "Treino importado", ["Leg press 45°", [60, 8, 4], [60, 8, 4], [60, 8, 4]]],
      ["2026-12-12", "Costas e tríceps", ["Puxador", [31.5, 8, 5], [31.5, 8, 5], [31.5, 8, 5]]],
    ],
  );

  it("texto grande não trava", () => {
    const start = performance.now();
    for (const text of [" ".repeat(1e5), "1/".repeat(5e4), "12/11\n" + "Stiff 3x10 40kg pse 8\n".repeat(4500), ("1x1".repeat(100) + "\n").repeat(330), "a:".repeat(5e4)]) p(text, T);
    expect(performance.now() - start).toBeLessThan(5000);
  });
});
