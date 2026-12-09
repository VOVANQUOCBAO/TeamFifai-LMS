const { readFile, readdir } = require('node:fs/promises');
const path = require('node:path');
const { pool } = require('../src/db');

const backend = path.join(__dirname, '..');
const seedRoot = path.join(backend, 'database', 'seeds');

async function seedFiles(directory, optional = false) {
  const folder = path.join(seedRoot, directory);
  let entries;
  try {
    entries = await readdir(folder, { withFileTypes: true });
  } catch (error) {
    if (optional && error.code === 'ENOENT') entries = [];
    else throw error;
  }
  const files = entries.filter((entry) => entry.isFile() && entry.name.endsWith('.sql'))
    .map((entry) => entry.name).sort();
  if (!files.length) {
    if (!optional) throw new Error(`Không có tệp SQL trong ${directory}.`);
    console.log(`Chưa có seed ${directory}; bỏ qua bước này.`);
  }
  return files.map((name) => path.join(folder, name));
}

async function commandFiles(command) {
  const schema = path.join(backend, 'schema.sql');
  const base = path.join(backend, 'seed.sql');
  switch (command) {
    case 'schema': return [schema];
    case 'seed': return [base];
    case 'seed:platform': return [base, ...await seedFiles('platform')];
    case 'seed:circulation': return seedFiles('circulation');
    case 'seed:all': return [base, ...await seedFiles('platform'), ...await seedFiles('circulation', true)];
    default: throw new Error('Lệnh schema/seed không hợp lệ.');
  }
}

async function run() {
  try {
    const files = await commandFiles(process.argv[2]);
    const client = await pool.connect();
    try {
      for (const file of files) {
        await client.query(await readFile(file, 'utf8'));
        console.log(`PostgreSQL · ${path.relative(backend, file)} thành công`);
      }
    } catch (error) {
      await client.query('ROLLBACK').catch(() => {});
      throw error;
    } finally {
      client.release();
    }
  } finally {
    await pool.end();
  }
}

run().catch((error) => {
  console.error('Thao tác PostgreSQL thất bại', error.code || error.message);
  process.exitCode = 1;
});
