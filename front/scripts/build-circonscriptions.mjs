// Génère public/data/circonscriptions-deputes.geojson :
// contours des circonscriptions législatives + député(e) en exercice (17e législature).
// Usage : node scripts/build-circonscriptions.mjs
import { unzipSync } from 'fflate';
import { mkdirSync, mkdtempSync, readdirSync, readFileSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { dirname, join } from 'node:path';
import { genererSql } from './sql.mjs';

const CONTOURS_URL =
  'https://static.data.gouv.fr/resources/contours-geographiques-des-circonscriptions-legislatives/20240613-191520/circonscriptions-legislatives-p10.geojson';
const DEPUTES_URL =
  'https://data.assemblee-nationale.fr/static/openData/repository/17/amo/deputes_actifs_mandats_actifs_organes/AMO10_deputes_actifs_mandats_actifs_organes.json.zip';
// Cas documentés uniquement (voir controverses.json) : chaque entrée doit citer au moins une source.
const controverses = JSON.parse(readFileSync(new URL('./controverses.json', import.meta.url), 'utf8'));
for (const c of controverses) if (!c.sources?.length) throw new Error(`controverse sans source : ${c.deputeId}`);
const OUT = 'public/data/circonscriptions-deputes.geojson';

// codes outre-mer des contours (ZA01…) -> codes département de l'Assemblée (971…)
const OUTRE_MER = { ZA: '971', ZB: '972', ZC: '973', ZD: '974', ZS: '975', ZM: '976', ZN: '988', ZP: '987', ZW: '986' };
const cle = (code) => (OUTRE_MER[code.slice(0, 2)] ?? code.slice(0, -2)) + code.slice(-2);

const download = async (url) => {
  const res = await fetch(url);
  if (!res.ok) throw new Error(`${url} -> ${res.status}`);
  return Buffer.from(await res.arrayBuffer());
};

const tmp = mkdtempSync(join(tmpdir(), 'deputes-'));
for (const [name, data] of Object.entries(unzipSync(await download(DEPUTES_URL)))) {
  if (!name.endsWith('.json')) continue;
  mkdirSync(join(tmp, name, '..'), { recursive: true });
  writeFileSync(join(tmp, name), data);
}
const json = (...p) => JSON.parse(readFileSync(join(tmp, 'json', ...p), 'utf8'));

const groupes = new Map();
for (const f of readdirSync(join(tmp, 'json', 'organe'))) {
  const o = json('organe', f).organe;
  if (o.codeType === 'GP') {
    groupes.set(o.uid, { sigle: o.libelleAbrev, nom: o.libelle, couleur: o.couleurAssociee });
  }
}

// clé = code département (tel que dans le jeu de contours) + n° de circonscription sur 2 chiffres
const deputes = new Map();
for (const f of readdirSync(join(tmp, 'json', 'acteur'))) {
  const a = json('acteur', f).acteur;
  const mandats = [a.mandats.mandat].flat();
  const an = mandats.find((m) => m.typeOrgane === 'ASSEMBLEE' && m.legislature === '17' && !m.dateFin);
  if (!an) continue;
  const gp = mandats.find((m) => m.typeOrgane === 'GP' && !m.dateFin);
  const { numDepartement, numCirco } = an.election.lieu;
  const groupe = groupes.get(gp?.organes.organeRef);
  deputes.set(`${numDepartement}${String(numCirco).padStart(2, '0')}`, {
    id: a.uid['#text'],
    civilite: a.etatCivil.ident.civ,
    prenom: a.etatCivil.ident.prenom,
    nom: a.etatCivil.ident.nom,
    groupe: groupe?.sigle ?? null,
    groupeNom: groupe?.nom ?? null,
    couleur: groupe?.couleur ?? null,
  });
}

const contours = JSON.parse((await download(CONTOURS_URL)).toString('utf8'));
const sansDepute = [];
for (const feat of contours.features) {
  const p = feat.properties;
  const k = cle(p.codeCirconscription);
  const d = deputes.get(k);
  if (d) {
    feat.properties = {
      ...p,
      depute: { ...d, controverses: controverses.filter((c) => c.deputeId === d.id).map(({ deputeId, ...c }) => c) },
    };
    deputes.delete(k);
  } else sansDepute.push(`${p.codeCirconscription} ${p.nomDepartement}`);
}

mkdirSync(dirname(OUT), { recursive: true });
writeFileSync(OUT, JSON.stringify(contours));
writeFileSync('../db/002_data.sql', genererSql(contours.features));
console.log(`${contours.features.length - sansDepute.length}/${contours.features.length} circonscriptions avec député`);
console.log('Circonscriptions sans député :', sansDepute.join(', ') || 'aucune');
console.log('Députés sans circonscription :', [...deputes].map(([k, d]) => `${k} ${d.nom}`).join(', ') || 'aucun');
