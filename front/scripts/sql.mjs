// Génère les INSERT (db/002_data.sql) à partir des features enrichies.
const q = (v) => (v == null ? 'NULL' : `'${String(v).replaceAll("'", "''")}'`);

export function genererSql(features) {
  const groupes = new Map();
  const deputes = [];
  for (const { properties: p } of features) {
    const d = p.depute;
    if (!d) continue;
    deputes.push(d);
    if (d.groupe) groupes.set(d.groupe, { nom: d.groupeNom, couleur: d.couleur });
  }

  const out = ['-- Généré par front/scripts/build-circonscriptions.mjs : ne pas modifier à la main.', 'BEGIN;'];
  for (const [sigle, g] of groupes) {
    out.push(`INSERT INTO groupe_politique (sigle, nom, couleur) VALUES (${q(sigle)}, ${q(g.nom)}, ${q(g.couleur)});`);
  }
  for (const d of deputes) {
    out.push(
      `INSERT INTO depute (id, civilite, prenom, nom, groupe_sigle) VALUES (${q(d.id)}, ${q(d.civilite)}, ${q(d.prenom)}, ${q(d.nom)}, ${q(d.groupe)});`,
    );
  }
  for (const f of features) {
    const p = f.properties;
    out.push(
      `INSERT INTO circonscription (code, code_departement, nom_departement, nom, depute_id, geom) VALUES (${q(p.codeCirconscription)}, ${q(p.codeDepartement)}, ${q(p.nomDepartement)}, ${q(p.nomCirconscription)}, ${q(p.depute?.id)}, ST_SetSRID(ST_GeomFromGeoJSON(${q(JSON.stringify(f.geometry))}), 4326));`,
    );
  }
  for (const d of deputes) {
    for (const c of d.controverses) {
      const id = `(SELECT currval(pg_get_serial_sequence('controverse', 'id')))`;
      out.push(
        `INSERT INTO controverse (depute_id, date_evenement, type, statut, resume) VALUES (${q(d.id)}, ${q(c.date)}, ${q(c.type)}, ${q(c.statut)}, ${q(c.resume)});`,
      );
      for (const url of c.sources) {
        out.push(`INSERT INTO controverse_source (controverse_id, url) VALUES (${id}, ${q(url)});`);
      }
    }
  }
  out.push('COMMIT;', '');
  return out.join('\n');
}
