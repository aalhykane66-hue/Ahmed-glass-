import fs from 'node:fs';
import { initializeApp, cert } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

const sourcePath = 'data/AHMED_GLASS_database_44_cartons.json';
const source = JSON.parse(fs.readFileSync(sourcePath, 'utf8'));
if (source.app !== 'AHMED GLASS' || source.format_version !== 1) {
  throw new Error('Unexpected AHMED GLASS catalog format.');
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

function normalize(value) {
  return String(value).normalize('NFKC').toLowerCase().replaceAll(' ', '').replaceAll('-', '').replaceAll('_', '');
}
function normalizeSpaced(value) {
  return String(value).normalize('NFKC').toLowerCase().trim().split(' ').filter(Boolean).join(' ');
}

for (const carton of cartons) {
  if (typeof carton.carton_name !== 'string') {
    throw new Error(`Invalid carton record: ${carton.carton_number}`);
  }
  const cartonNumber = Number(carton.carton_number);
  const nestedGroups = Array.isArray(carton.groups);
  const compatibilityGroups = nestedGroups
    ? carton.groups
    : [{ group_code: `CARTON-${cartonNumber}`, group_name: carton.carton_name, models: carton.models }];
  if (!Array.isArray(compatibilityGroups) || compatibilityGroups.length === 0) {
    throw new Error(`Carton ${cartonNumber} has no compatibility groups.`);
  }

  let entryIndex = 0;
  compatibilityGroups.forEach((compatibilityGroup, groupIndex) => {
    if (!compatibilityGroup || !Array.isArray(compatibilityGroup.models)) {
      throw new Error(`Invalid compatibility group ${groupIndex + 1} in carton ${cartonNumber}`);
    }
    const groupId = nestedGroups ? cartonNumber * 1000 + groupIndex + 1 : cartonNumber;
    const suppliedGroupCode = compatibilityGroup.group_code || compatibilityGroup.code || `GROUP-${groupIndex + 1}`;
    const code = nestedGroups
      ? `CARTON-${cartonNumber}-${String(suppliedGroupCode)}`
      : `CARTON-${cartonNumber}`;
    const groupName = String(
      compatibilityGroup.group_name ||
      compatibilityGroup.name ||
      (nestedGroups ? `مجموعة ${groupIndex + 1}` : carton.carton_name)
    ).trim();

    groups[String(groupId)] = {
      code,
      carton_number: cartonNumber,
      normalized_code: normalize(code),
      name: groupName,
      normalized_name: normalizeSpaced(groupName),
      screen_size_inch: compatibilityGroup.screen_size_inch || '',
      dimensions_mm: compatibilityGroup.dimensions_mm || '',
      glass_shape: compatibilityGroup.glass_shape || '',
      notes: compatibilityGroup.notes || 'مجموعة توافق داخل الكارتونة حسب تصنيف المستخدم.',
      search_blob: `${normalize(code)} ${normalize(groupName)} ${normalizeSpaced(groupName)}`,
      is_demo: false,
      created_at: now,
      updated_at: now
    };

    compatibilityGroup.models.forEach((rawModel, index) => {
      if (typeof rawModel !== 'string' || !rawModel.trim()) {
        throw new Error(`Empty or invalid model in carton ${cartonNumber}, group ${groupIndex + 1}, item ${index + 1}`);
      }
      entryIndex++;
      const displayName = rawModel.trim();
      const firstSpace = displayName.indexOf(' ');
      const brand = firstSpace < 0 ? '' : displayName.slice(0, firstSpace);
      const modelName = firstSpace < 0 ? displayName : displayName.slice(firstSpace).trim();
      const docId = String(cartonNumber * 100000 + entryIndex);
      const normalizedModel = normalizeSpaced(displayName);
      phones[docId] = {
        brand,
        normalized_brand: normalizeSpaced(brand),
        model_name: modelName,
        normalized_model: normalizedModel,
        display_name: displayName,
        aliases: '',
        identity_key: `${normalize(brand)}::${normalize(modelName)}`,
        search_blob: `${normalize(displayName)} ${normalizedModel} ${normalizeSpaced(groupName)}`,
        group_id: groupId,
        is_verified: true,
        verification_note: `مدرج ضمن الكارتونة ${cartonNumber} حسب قائمة المستخدم.`,
        is_demo: false,
        created_at: now,
        updated_at: now
      };
      modelEntries++;
    });
  });
}
if (modelEntries !== cartons.reduce((n, c) => n + c.models.length, 0) || modelEntries === 0) {
  throw new Error('Catalog model-entry validation failed.');
}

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
  console.log(`Validated ${Object.keys(groups).length} cartons and ${modelEntries} model entries.`);
  await publishCollection('compatibility_groups', groups);
  await publishCollection('phone_models', phones);
  console.log(`PUBLISH COMPLETE: ${Object.keys(groups).length} cartons and ${modelEntries} model entries in ahmed-glass-4b3d2.`);
} finally {
  await app.delete();
}
