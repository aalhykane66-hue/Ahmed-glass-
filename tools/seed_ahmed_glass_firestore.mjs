import fs from 'node:fs';
import { initializeApp, cert } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

const sourcePath = 'data/AHMED_GLASS_database_44_cartons.json';
const source = JSON.parse(fs.readFileSync(sourcePath, 'utf8'));

// Version 2 requires explicit compatibility groups. This deliberately blocks
// publishing the old flat "models" format, which would merge A and B.
if (source.app !== 'AHMED GLASS' || source.format_version !== 2) {
  throw new Error('Expected AHMED GLASS catalog format_version 2 with explicit groups. Old catalog was NOT published or deleted.');
}
const cartons = source.cartons;
if (!Array.isArray(cartons) || cartons.length !== 44 || source.carton_count !== 44) {
  throw new Error('Expected exactly 44 cartons; refusing to publish.');
}
const expectedNumbers = Array.from({ length: 44 }, (_, i) => i + 1);
const actualNumbers = cartons.map(c => Number(c.carton_number));
if (actualNumbers.some((n, i) => n !== expectedNumbers[i])) {
  throw new Error('Carton numbers must be consecutive from 1 to 44.');
}

const now = Date.now();
const groups = {};
const phones = {};
let modelEntries = 0;
let groupEntries = 0;

function normalize(value) {
  return String(value).normalize('NFKC').toLowerCase().replaceAll(' ', '').replaceAll('-', '').replaceAll('_', '');
}
function normalizeSpaced(value) {
  return String(value).normalize('NFKC').toLowerCase().trim().split(/\s+/).filter(Boolean).join(' ');
}

for (const carton of cartons) {
  if (typeof carton.carton_name !== 'string' || !Array.isArray(carton.groups) || carton.groups.length === 0) {
    throw new Error(`Carton ${carton.carton_number} must contain a non-empty groups array; refusing to merge models.`);
  }
  const cartonNumber = Number(carton.carton_number);
  const seenLabels = new Set();
  carton.groups.forEach((group, groupIndex) => {
    if (!group || typeof group.label !== 'string' || !group.label.trim() || !Array.isArray(group.models) || group.models.length === 0) {
      throw new Error(`Invalid group ${groupIndex + 1} in carton ${cartonNumber}.`);
    }
    const label = group.label.trim().toUpperCase();
    if (seenLabels.has(label)) throw new Error(`Duplicate group label ${label} in carton ${cartonNumber}.`);
    seenLabels.add(label);
    const groupId = String(cartonNumber * 100 + groupIndex + 1);
    const code = `CARTON-${cartonNumber}-GROUP-${label}`;
    const groupName = `${carton.carton_name} - المجموعة ${label}`;
    groups[groupId] = {
      code,
      normalized_code: normalize(code),
      name: groupName,
      normalized_name: normalizeSpaced(groupName),
      carton_number: cartonNumber,
      group_label: label,
      screen_size_inch: '',
      dimensions_mm: '',
      glass_shape: '',
      notes: 'مجموعة توافق مستقلة محفوظة حسب قائمة المستخدم.',
      search_blob: `${normalize(code)} ${normalizeSpaced(groupName)} carton ${cartonNumber} ${normalize(label)}`,
      is_demo: false,
      created_at: now,
      updated_at: now
    };
    groupEntries++;

    group.models.forEach((rawModel, index) => {
      if (typeof rawModel !== 'string' || !rawModel.trim()) {
        throw new Error(`Empty or invalid model in carton ${cartonNumber}, group ${label}, item ${index + 1}.`);
      }
      const displayName = rawModel.trim();
      const firstSpace = displayName.indexOf(' ');
      const brand = firstSpace < 0 ? '' : displayName.slice(0, firstSpace);
      const modelName = firstSpace < 0 ? displayName : displayName.slice(firstSpace).trim();
      // IDs are deterministic per physical entry, preserving repeats across cartons/groups.
      const docId = String(cartonNumber * 100000 + groupIndex * 1000 + index + 1);
      const normalizedModel = normalizeSpaced(displayName);
      phones[docId] = {
        brand,
        normalized_brand: normalizeSpaced(brand),
        model_name: modelName,
        normalized_model: normalizedModel,
        display_name: displayName,
        aliases: '',
        identity_key: `${normalize(displayName)}::carton-${cartonNumber}::group-${label}::${index + 1}`,
        search_blob: `${normalize(displayName)} ${normalizedModel} ${normalizeSpaced(groupName)}`,
        group_id: Number(groupId),
        carton_number: cartonNumber,
        group_label: label,
        is_verified: true,
        verification_note: `مدرج ضمن ${groupName} حسب قائمة المستخدم.`,
        is_demo: false,
        created_at: now,
        updated_at: now
      };
      modelEntries++;
    });
  });
}

if (modelEntries === 0 || groupEntries < 44) {
  throw new Error('Catalog validation failed: expected at least 44 non-empty compatibility groups.');
}
const expectedModels = cartons.reduce((n, c) => n + c.groups.reduce((m, g) => m + g.models.length, 0), 0);
if (modelEntries !== expectedModels) throw new Error('Catalog model-entry count mismatch.');

const serviceAccountPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
if (!serviceAccountPath) throw new Error('Missing Firebase service account credentials.');
const serviceAccount = JSON.parse(fs.readFileSync(serviceAccountPath, 'utf8'));
if (serviceAccount.project_id !== 'ahmed-glass-4b3d2') {
  throw new Error('Service account belongs to a different Firebase project.');
}

const app = initializeApp({ credential: cert(serviceAccount), projectId: 'ahmed-glass-4b3d2' });
const db = getFirestore(app);

async function publishCollection(collectionName, docs) {
  const collection = db.collection(collectionName);
  const entries = Object.entries(docs);
  for (let offset = 0; offset < entries.length; offset += 400) {
    const batch = db.batch();
    for (const [id, data] of entries.slice(offset, offset + 400)) {
      batch.set(collection.doc(id), data);
    }
    await batch.commit();
    console.log(`${collectionName}: published ${Math.min(offset + 400, entries.length)}/${entries.length}`);
  }

  const existing = await collection.get();
  const stale = existing.docs.filter(doc => !Object.prototype.hasOwnProperty.call(docs, doc.id));
  for (let offset = 0; offset < stale.length; offset += 400) {
    const batch = db.batch();
    for (const doc of stale.slice(offset, offset + 400)) batch.delete(doc.ref);
    await batch.commit();
    console.log(`${collectionName}: removed ${Math.min(offset + 400, stale.length)}/${stale.length} old documents`);
  }
}

try {
  console.log(`Validated ${groupEntries} independent compatibility groups and ${modelEntries} model entries across 44 cartons.`);
  await publishCollection('compatibility_groups', groups);
  await publishCollection('phone_models', phones);
  console.log(`PUBLISH COMPLETE: ${groupEntries} groups and ${modelEntries} model entries in ahmed-glass-4b3d2.`);
} finally {
  await app.delete();
}
