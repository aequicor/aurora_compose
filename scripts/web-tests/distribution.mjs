import assert from 'node:assert/strict';
import fs from 'node:fs/promises';
import http from 'node:http';
import path from 'node:path';

export async function serveDistribution(dist, prefix) {
  const mime = { '.html': 'text/html', '.js': 'text/javascript', '.css': 'text/css',
    '.wasm': 'application/wasm', '.ttf': 'font/ttf', '.otf': 'font/otf', '.woff2': 'font/woff2' };

  async function asset(relative) {
    const file = path.resolve(dist, relative);
    assert.ok(file.startsWith(`${dist}${path.sep}`), `Path outside distribution: ${relative}`);
    return { body: await fs.readFile(file), contentType: mime[path.extname(file)] ?? 'application/octet-stream' };
  }

  // A real HTTP origin with no root-level assets catches broken project-site URLs.
  const server = http.createServer(async (request, response) => {
    try {
      const url = new URL(request.url, 'http://localhost');
      if (url.pathname === '/favicon.ico') { response.writeHead(204).end(); return; }
      if (!url.pathname.startsWith(prefix)) { response.writeHead(404).end(); return; }
      const file = await asset(decodeURIComponent(url.pathname.slice(prefix.length)) || 'index.html');
      response.writeHead(200, { 'Content-Type': file.contentType });
      response.end(file.body);
    } catch {
      response.writeHead(404).end();
    }
  });
  await new Promise((resolve, reject) => {
    server.once('error', reject);
    server.listen(0, '127.0.0.1', resolve);
  });
  const origin = `http://127.0.0.1:${server.address().port}`;
  return { origin, asset, server };
}

export async function paint(page) {
  await page.evaluate(() => new Promise((resolve) => requestAnimationFrame(() => requestAnimationFrame(resolve))));
}

export async function clickCenter(page, locator) {
  const { x, y, width, height } = await locator.boundingBox();
  await page.mouse.click(x + width / 2, y + height / 2);
}

export async function openCatalogChat(page) {
  const search = page.locator('#catalog-search');
  // The first Compose frame follows the web runtime and font initialization.
  await search.waitFor({ timeout: 30000 });
  await paint(page);
  await clickCenter(page, search);
  await page.locator('.compose-backing-field:focus').waitFor({ state: 'attached' });
  // Keep text replacement separate from Compose's pending caret updates.
  // A single CDP batch can otherwise apply offsets from the previous search
  // to the shorter query before the selection has reached the backing field.
  await paint(page);
  await page.keyboard.press('ControlOrMeta+a');
  await paint(page);
  await page.keyboard.insertText('AgentChat');
  await paint(page);
  // Other component pages can have a related link with the same title, far below the viewport.
  const row = page.locator('#section-Composer').getByRole('button', { name: 'Агентский чат', exact: true });
  await row.waitFor();
  await page.waitForTimeout(400);
  await paint(page);
  await clickCenter(page, row);
  // The reply and quote documentation also mount real input fields.
  // Wait for the editor in the conversation, not a departing example.
  await page.locator('#agent-chat #chat-input').waitFor();
  await page.waitForTimeout(450);
  await paint(page);
}
