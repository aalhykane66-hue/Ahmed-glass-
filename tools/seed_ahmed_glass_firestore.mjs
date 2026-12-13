import fs from 'node:fs';
import admin from 'firebase-admin';

const seedPath = 'data/AHMED_GLASS_Firebase_Seed.json';
const serviceAccountPath = process.env.GOOGLE_APPLICATION_CREDENTIALS;
if (!serviceAccountPath) throw new Error('Missing Firebase service account credentials.');
if (!fs.existsSync(seedPath)) throw new Error('Missing data/AHMED_GLASS_Firebase_Seed.json');

const seed = JSON.parse(fs.readFileSync(seedPath, 'utf8'));
if (seed.format !== 'ahmed_glass_firestore_seed') throw new Error('Unexpected seed format.');
if (seed.project !== 'ahmed-glass-4b3d2') throw new Error('Unexpected Firebase project.');
const groups = seed.collections?.compatibility_groups ?? {};
const phones = seed.collections?.phone_models ?? {};
if (Object.keys(groups).length !== 45 || Object.keys(phones).length !== 502) {
  throw new Error('Catalog count check failed; refusing to publish.');
}

const serviceAccount = JSON.parse(fs.readFileSync(serviceAccountPath, 'utf8'));
if (serviceAccount.project_id !== seed.project) throw new Error('Service account belongs to a different Firebase project.');

admin.initializeApp({ credential: admin.credential.cert(serviceAccount), projectId: seed.project });
const db = admin.firestore();

async function publish(collectionName, docs) {
  const entries = Object.entries(docs);
  for (let offset = 0; offset < entries.length; offset += 400) {
    const batch = db.batch();
    for (const [id, data] of entries.slice(offset, offset + 400)) {
      batch.set(db.collection(collectionName).doc(id), data);
    }
    await batch.commit();
    console.log(`${collectionName}: ${Math.min(offset + 400, entries.length)}/${entries.length}`);
  }
}

try {
  await publish('compatibility_groups', groups);
  await publish('phone_models', phones);
  console.log('PUBLISH COMPLETE: 45 groups and 502 models.');
} finally {
  await admin.app().delete();
}
