// main.js — app entry point

import * as state from './state.js';
import { render } from './render.js';
import { initEvents } from './events.js';

async function boot() {
  await state.loadAll();
  initEvents();
  render();

  // Live re-render every 60s so overdue/orbit states and "Today" labels
  // stay accurate even if the tab is left open across midnight.
  setInterval(render, 60000);
}

boot().catch((err) => {
  console.error('Failed to start Thread:', err);
  document.body.innerHTML = `
    <div style="padding: 48px; font-family: sans-serif; color: #e8e6e3; background: #15161a; height: 100vh;">
      <h2>Something went wrong starting the app</h2>
      <p style="color: #8b8d96; margin-top: 8px;">${err.message}</p>
      <p style="color: #8b8d96; margin-top: 8px; font-size: 13px;">This app needs IndexedDB support — try a different browser if this persists.</p>
    </div>
  `;
});
