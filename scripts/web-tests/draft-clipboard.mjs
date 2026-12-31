/** Observe both Web clipboard paths without reading or writing the user's clipboard. */
export async function interceptDraftClipboard(page) {
  await page.addInitScript(() => {
    window.copies = [];
    // Native copy/cut arrives before the deferred Compose key event.
    function capture(event) {
      const payload = {};
      event.preventDefault();
      window.copies.push(payload);
      Object.defineProperty(event.clipboardData, 'setData', {
        value(type, value) {
          if (event.type === 'cut' && window.rejectDraftCut) {
            throw new DOMException('Denied by test', 'NotAllowedError');
          }
          payload[type] = value;
        },
      });
    }
    window.addEventListener('copy', capture, true);
    window.addEventListener('cut', capture, true);
    Object.defineProperty(navigator, 'clipboard', {
      configurable: true,
      value: {
        async writeText(text) { window.copies.push({ 'text/plain': text }); },
        async write(items) {
          for (const item of items) {
            const payload = {};
            for (const type of item.types) payload[type] = await (await item.getType(type)).text();
            window.copies.push(payload);
          }
        },
      },
    });
  });
}
