import fs from 'node:fs';
import { initializeApp, cert } from 'firebase-admin/app';
import { getFirestore } from 'firebase-admin/firestore';

const sourcePath = 'data/AHMED_GLASS_database_44_cartons.json';
const source = JSON.parse(fs.readFileSync(sourcePath, 'utf8'));
const cartons = source.cartons;

if (source.total_cartons !== 44 || !Array.isArray(cartons) || cartons.length !== 44) {
  throw new Error('Expected the approved grouped 44-carton inventory; refusing to publish.');
}
if (cartons.some((c, i) => Number(c.carton_number) !== i + 1)) {
  throw new Error('Carton numbers must be consecutive from 1 to 44.');
}

const now = Date.now();
const groups = {};
const phones = {};
let rawModelEntries = 0;
let sameGroupDuplicatesSkipped = 0;

function normalize(value) {
  return String(value).normalize('NFKC').toLowerCase().replaceAll(' ', '').replaceAll('-', '').replaceAll('_', '');
}
function normalizeSpaced(value) {
  return String(value).normalize('NFKC').toLowerCase().trim().split(/\s+/).filter(Boolean).join(' ');
}

for (const carton of cartons) {
  if (!carton.groups || typeof carton.groups !== 'object' || Array.isArray(carton.groups)) {
    throw new Error('Carton ' + carton.carton_number + ' has no explicit groups; refusing to merge groups.');
  }
  const labels = Object.keys(carton.groups);
  if (!labels.length || labels.some(label => !['A', 'B', 'ALL'].includes(label.toUpperCase()))) {
    throw new Error('Carton ' + carton.carton_number + ' has an empty or unsupported group label.');
  }
  const cartonNumber = Number(carton.carton_number);
  const seenLabels = new Set();

  labels.forEach((rawLabel, groupIndex) => {
    const label = rawLabel.trim().toUpperCase();
    const models = carton.groups[rawLabel];
    if (seenLabels.has(label)) throw new Error('Duplicate group label ' + label + ' in carton ' + cartonNumber + '.');
    seenLabels.add(label);
    if (!Array.isArray(models) || models.length === 0) {
      throw new Error('Group ' + label + ' in carton ' + cartonNumber + ' is empty or invalid.');
    }

    const groupId = String(cartonNumber * 100 + groupIndex + 1);
    const code = 'C' + cartonNumber + '-' + label;
    const groupName = 'الكارتون رقم ' + cartonNumber + ' - المجموعة ' + label;
    groups[groupId] = {
      code,
      normalized_code: normalize(code),
      name: groupName,
      normalized_name: normalizeSpaced(groupName),
      screen_size_inch: '',
      dimensions_mm: '',
      glass_shape: '',
      notes: 'مجموعة توافق مستقلة محفوظة كما وردت في قاعدة بيانات الكراتين المعتمدة.' ,
      search_blob: normalize(code) + ' ' + normalizeSpaced(groupName) + ' الكارتون ' + cartonNumber + ' ' + normalize(label),
      is_demo: false,
      created_at: now,
      updated_at: now
    };

    const seenInGroup = new Set();
    models.forEach((rawModel, index) => {
      rawModelEntries++;
      if (typeof rawModel !== 'string' || !rawModel.trim()) {
        throw new Error('Invalid model in carton ' + cartonNumber + ', group ' + label + ', item ' + (index + 1) + '.');
      }
      const displayName = rawModel.trim();
      const firstSpace = displayName.indexOf(' ');
      if (firstSpace <= 0 || firstSpace === displayName.length - 1) {
        throw new Error('Model must include brand and model name: "' + displayName + '" in carton ' + cartonNumber + '.');
      }
      const brand = displayName.slice(0, firstSpace).trim();
      const modelName = displayName.slice(firstSpace + 1).trim();
      const identityKey = normalize(brand) + '::' + normalize(modelName);
      if (seenInGroup.has(identityKey)) {
        sameGroupDuplicatesSkipped++;
        return;
      }
      seenInGroup.add(identityKey);

      const docId = String(cartonNumber * 100000 + groupIndex * 1000 + index + 1);
      const normalizedBrand = normalizeSpaced(brand);
      const normalizedModel = normalizeSpaced(modelName);
      phones[docId] = {
        brand,
        normalized_brand: normalizedBrand,
        model_name: modelName,
        normalized_model: normalizedModel,
        display_name: displayName,
        aliases: '',
        identity_key: identityKey,
        search_blob: normalize(brand) + ' ' + normalize(modelName) + ' ' + normalize(displayName) + ' ' + normalizedBrand + ' ' + normalizedModel,
        group_id: Number(groupId),
        carton_number: cartonNumber,
        group_label: label,
        is_verified: true,
        verification_note: 'هذا الموديل مدرج في الكارتون رقم ' + cartonNumber + '، المجموعة ' + label + '، حسب قاعدة البيانات المعتمدة.',
        is_demo: false,
        created_at: now,
        updated_at: now
      };
    });
  });
}

const expectedGroups = cartons.reduce((n, c) => n + Object.keys(c.groups).length, 0);
if (Object.keys(groups).length !== expectedGroups || Object.keys(phones).length === 0) {
  throw new Error('Catalog validation failed: group or model count mismatch.');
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
    console.log(collectionName + ': published ' + Math.min(offset + 400, entries.length) + '/' + entries.length);
  }
  const existing = await collection.get();
  const stale = existing.docs.filter(doc => !Object.prototype.hasOwnProperty.call(docs, doc.id));
  for (let offset = 0; offset < stale.length; offset += 400) {
    const batch = db.batch();
    for (const doc of stale.slice(offset, offset + 400)) batch.delete(doc.ref);
    await batch.commit();
    console.log(collectionName + ': removed ' + Math.min(offset + 400, stale.length) + '/' + stale.length + ' old documents');
  }
}

try {
  console.log('Validated ' + Object.keys(groups).length + ' groups and ' + Object.keys(phones).length + ' model rows; source rows=' + rawModelEntries + '; redundant same-group rows skipped=' + sameGroupDuplicatesSkipped + '.');
  await publishCollection('compatibility_groups', groups);
  await publishCollection('phone_models', phones);
  console.log('PUBLISH COMPLETE: ' + Object.keys(groups).length + ' groups and ' + Object.keys(phones).length + ' model rows in ahmed-glass-4b3d2.');
} finally {
  await app.delete();
}
